#!/bin/sh
# Waits for the Stash 2 library scan to finish, then runs the song-identification batch (reports only).
until [ "$(curl -s -H 'Content-Type: application/json' -d '{"query":"{ jobQueue { id } }"}' http://192.168.1.172:10000/graphql | grep -c '"id"')" = "0" ]; do sleep 30; done
docker exec gig-songid python -u /app/batch.py >> /mnt/user/appdata/gig-songid/reports/batch.log 2>&1