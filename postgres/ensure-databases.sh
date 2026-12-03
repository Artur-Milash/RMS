#!/bin/sh
set -eu

until pg_isready -h postgres -U "$POSTGRES_USER" -d postgres; do
  sleep 2
done

for database in restaurant_core restaurant_orders restaurant_reservations restaurant_reporting; do
  exists=$(psql -h postgres -U "$POSTGRES_USER" -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname = '$database'")
  if [ "$exists" != "1" ]; then
    createdb -h postgres -U "$POSTGRES_USER" "$database"
  fi
done
