#!/bin/bash
# EC2 user data (Amazon Linux 2023, arm64 / t4g). Paste into "Advanced details -> User data" when launching.
set -euxo pipefail

dnf install -y docker git
systemctl enable --now docker
usermod -aG docker ec2-user

# Docker Compose v2 + Buildx plugins (not packaged in AL2023)
PLUGINS=/usr/local/lib/docker/cli-plugins
mkdir -p "$PLUGINS"
curl -fsSL https://github.com/docker/compose/releases/latest/download/docker-compose-linux-aarch64 -o "$PLUGINS/docker-compose"
BUILDX=$(curl -fsSL https://api.github.com/repos/docker/buildx/releases/latest | grep -m1 '"tag_name"' | cut -d'"' -f4)
curl -fsSL "https://github.com/docker/buildx/releases/download/${BUILDX}/buildx-${BUILDX}.linux-arm64" -o "$PLUGINS/docker-buildx"
chmod +x "$PLUGINS"/*

# 2 GB swap: the Maven build inside Docker needs headroom on a 2 GB instance
fallocate -l 2G /swapfile && chmod 600 /swapfile && mkswap /swapfile && swapon /swapfile
echo '/swapfile swap swap defaults 0 0' >> /etc/fstab
