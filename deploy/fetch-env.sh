#!/usr/bin/env bash
# Builds .env on the EC2 server from SSM Parameter Store (/cgm/*).
# The instance role needs ssm:GetParametersByPath on /cgm and kms:Decrypt for SecureString.
set -euo pipefail
REGION="${AWS_REGION:-eu-central-1}"
cd "$(dirname "$0")/.."
aws ssm get-parameters-by-path --region "$REGION" --path /cgm --with-decryption \
  --query 'Parameters[].[Name,Value]' --output text \
  | while IFS=$'\t' read -r name value; do echo "${name#/cgm/}=${value}"; done > .env
chmod 600 .env
echo "Wrote .env with keys: $(cut -d= -f1 .env | tr '\n' ' ')"
