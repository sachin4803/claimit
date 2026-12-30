#!/usr/bin/env bash
# Downloads police stations, post offices, petrol pumps, bus stations and colleges around a point
# from OpenStreetMap, once, into local/safe-places.tsv. The app loads that file when it starts.
#
# Usage:  bash local/fetch-safe-places.sh [latitude] [longitude] [km]     (default: 15 km around Udupi)
# Please do not run it again and again: the server is shared and meant for occasional use.
set -euo pipefail

latitude="${1:-13.3409}"
longitude="${2:-74.7421}"
km="${3:-15}"
for number in "$latitude" "$longitude" "$km"; do
    [[ "$number" =~ ^-?[0-9]+(\.[0-9]+)?$ ]] || { echo "Not a number: $number" >&2; exit 1; }
done

server="${OVERPASS_URL:-https://overpass-api.de/api/interpreter}"
file="$(cd "$(dirname "$0")" && pwd)/safe-places.tsv"
metres="$(awk "BEGIN { printf \"%d\", $km * 1000 }")"
query="[out:csv(\"amenity\",\"name\",::lat,::lon;false)][timeout:60];
nwr[\"amenity\"~\"^(police|post_office|fuel|bus_station|college|university)\$\"](around:${metres},${latitude},${longitude});
out center;"

curl --fail --silent --show-error --user-agent "ClaimIt student project" \
    --data-urlencode "data=${query}" "$server" --output "$file.part"
mv "$file.part" "$file"
echo "Saved $(wc -l < "$file" | tr -d ' ') places to $file"
echo "Data from OpenStreetMap contributors."
