#!/bin/bash
set -e
cd "$(dirname "$0")/../../docker/seaweedfs"
docker compose -f seaweedfs-compose.yml down -v