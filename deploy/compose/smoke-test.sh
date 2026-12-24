#!/usr/bin/env bash
# Smoke test for the local infrastructure. The same script runs on a laptop and in CI.
#   deploy/compose/smoke-test.sh
# Expects the stack to be up:  docker compose -f deploy/compose/compose.yaml up -d --wait
set -euo pipefail
export MSYS_NO_PATHCONV=1   # stop Git Bash on Windows from rewriting /opt/... paths

COMPOSE="docker compose -f $(dirname "$0")/compose.yaml"
KAFKA_BIN=/opt/kafka/bin
pass() { echo "  [PASS] $*"; }
fail() { echo "  [FAIL] $*"; exit 1; }

echo "Postgres: one database per service"
dbs=$($COMPOSE exec -T postgres psql -U postgres -tAc "select string_agg(datname, ',' order by datname) from pg_database where datname in ('catalog','inventory','orders','payments','keycloak')")
[[ "$dbs" == "catalog,inventory,keycloak,orders,payments" ]] && pass "$dbs" || fail "got '$dbs'"

echo "Redis: responds and keeps data in memory without eviction"
[[ "$($COMPOSE exec -T redis redis-cli ping | tr -d '\r')" == "PONG" ]] && pass "PONG" || fail "no PONG"
policy=$($COMPOSE exec -T redis redis-cli config get maxmemory-policy | tail -1 | tr -d '\r')
[[ "$policy" == "noeviction" ]] && pass "maxmemory-policy=$policy" || fail "policy is $policy"

echo "Kafka: produce and consume one message"
topic="smoke-$(date +%s)"
$COMPOSE exec -T kafka $KAFKA_BIN/kafka-topics.sh --bootstrap-server localhost:9092 --create --topic "$topic" --partitions 1 --replication-factor 1 >/dev/null
echo "ping" | $COMPOSE exec -T kafka $KAFKA_BIN/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic "$topic"
msg=$($COMPOSE exec -T kafka $KAFKA_BIN/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic "$topic" --from-beginning --max-messages 1 --timeout-ms 20000 2>/dev/null | tr -d '\r')
$COMPOSE exec -T kafka $KAFKA_BIN/kafka-topics.sh --bootstrap-server localhost:9092 --delete --topic "$topic" >/dev/null
[[ "$msg" == "ping" ]] && pass "round trip on $topic" || fail "received '$msg'"

echo "Keycloak: test user can log in to the flash-sale realm"
token=$(curl -sf -X POST "http://localhost:${KEYCLOAK_PORT:-8180}/realms/flash-sale/protocol/openid-connect/token" \
  -d grant_type=password -d client_id=flash-sale-load-test \
  -d username=buyer1 -d password=buyer1-local-only)
[[ "$token" == *'"access_token"'* ]] && pass "buyer1 received an access token" || fail "no token"

echo "All infrastructure smoke tests passed."
