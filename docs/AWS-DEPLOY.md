# Wdrożenie walmart-cgm na AWS (EC2 + Docker)

Architektura: jedna maszyna EC2 (t4g.small, ARM, Amazon Linux 2023), na niej `docker compose -f compose.prod.yaml` z aplikacją i Postgresem.
Sekrety w SSM Parameter Store (`/cgm/*`), zamieniane na `.env` na serwerze przez `deploy/fetch-env.sh`.
**Brak otwartych portów**: łączysz się przez SSM Session Manager (bez SSH i kluczy), API oglądasz przez tunel.

Region: `eu-central-1` (Frankfurt). Wszystkie komendy `aws` uruchamiasz lokalnie (WSL), po `aws configure`.

## 0. Wymagania (raz)
- Konto AWS, MFA na root, alert budżetowy (np. 5 USD), użytkownik IAM / SSO z uprawnieniami admina, `aws configure`.
- Lokalnie: [Session Manager plugin](https://docs.aws.amazon.com/systems-manager/latest/userguide/session-manager-working-with-install-plugin.html) do `aws ssm start-session`.
- Kod w prywatnym repo na GitHubie (serwer zrobi `git clone`).

## 1. Sekrety w SSM
```bash
R=eu-central-1
aws ssm put-parameter --region $R --type SecureString --name /cgm/DEXCOM_USER --value 'twoj_login'
aws ssm put-parameter --region $R --type SecureString --name /cgm/DEXCOM_PASS --value 'twoje_haslo'
aws ssm put-parameter --region $R --type SecureString --name /cgm/DB_USER --value 'cgm'
aws ssm put-parameter --region $R --type SecureString --name /cgm/DB_PASS --value "$(openssl rand -base64 24 | tr -d '/+=')"
```
(Spacja na początku linii w bashu = komenda nie trafia do historii.)

## 2. Rola IAM dla maszyny
```bash
aws iam create-role --role-name cgm-ec2 --assume-role-policy-document '{
  "Version":"2012-10-17","Statement":[{"Effect":"Allow","Principal":{"Service":"ec2.amazonaws.com"},"Action":"sts:AssumeRole"}]}'
aws iam attach-role-policy --role-name cgm-ec2 --policy-arn arn:aws:iam::aws:policy/AmazonSSMManagedInstanceCore
ACCOUNT=$(aws sts get-caller-identity --query Account --output text)
aws iam put-role-policy --role-name cgm-ec2 --policy-name cgm-read-params --policy-document "{
  \"Version\":\"2012-10-17\",\"Statement\":[{\"Effect\":\"Allow\",\"Action\":\"ssm:GetParametersByPath\",
  \"Resource\":\"arn:aws:ssm:eu-central-1:${ACCOUNT}:parameter/cgm\"}]}"
aws iam create-instance-profile --instance-profile-name cgm-ec2
aws iam add-role-to-instance-profile --instance-profile-name cgm-ec2 --role-name cgm-ec2
```
(Parametry SecureString z domyślnym kluczem `aws/ssm` nie wymagają dodatkowego `kms:Decrypt`.)

## 3. Uruchomienie EC2 (konsola: EC2 → Launch instance)
- Name: `cgm`
- AMI: **Amazon Linux 2023**, architektura **64-bit (Arm)**
- Instance type: **t4g.small** (2 GB RAM)
- Key pair: *Proceed without a key pair* (logujemy się przez SSM)
- Network: domyślne VPC, publiczny IP włączony (potrzebny do wyjścia do Dexcom/GitHub)
- Security group: nowa, **usuń regułę SSH** — zero reguł przychodzących
- Storage: 20 GB gp3
- Advanced details → IAM instance profile: `cgm-ec2`
- Advanced details → User data: wklej zawartość `deploy/ec2-user-data.sh`

Odczekaj ~3 min, aż instancja pojawi się w *Systems Manager → Fleet Manager*.

## 4. Pierwsze wdrożenie
```bash
aws ssm start-session --region eu-central-1 --target i-XXXXXXXX
# na serwerze:
sudo su - ec2-user
git clone https://github.com/<ty>/walmart-cgm.git && cd walmart-cgm
./deploy/fetch-env.sh
docker compose -f compose.prod.yaml up -d --build
docker compose -f compose.prod.yaml logs -f app    # szukaj "Dexcom sync: window ..."
```
Repo prywatne: przy `git clone` podaj login GitHuba i [fine-grained token](https://github.com/settings/personal-access-tokens) (tylko read na to repo) zamiast hasła.

## 5. Podgląd API z laptopa (tunel)
```bash
aws ssm start-session --region eu-central-1 --target i-XXXXXXXX \
  --document-name AWS-StartPortForwardingSession --parameters portNumber=8080,localPortNumber=8080
```
Potem w przeglądarce: http://localhost:8080/api/readings

## 6. Aktualizacja
```bash
cd ~/walmart-cgm && git pull && docker compose -f compose.prod.yaml up -d --build
```
Zmiana hasła Dexcom: `aws ssm put-parameter --overwrite ...`, potem na serwerze `./deploy/fetch-env.sh && docker compose -f compose.prod.yaml up -d`.

## Koszty (orientacyjnie)
t4g.small + 20 GB gp3 + publiczny IPv4 to kilkanaście USD/mies. poza kredytami. Nowe konta mają do 200 USD kredytów.
Maszynę można zatrzymać (Stop), wtedy płacisz tylko za dysk i IP; dane w Postgresie zostają (wolumen na dysku).
Po >24 h przerwy w Share brakuje danych z tego okresu (w logu jest ostrzeżenie).
