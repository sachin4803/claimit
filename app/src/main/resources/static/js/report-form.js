(function () {
    'use strict';

    const START = [13.3409, 74.7421]; // Udupi
    const MAX_PHOTO_BYTES = 12 * 1024 * 1024;
    const byId = (id) => document.getElementById(id);

    // ---- Map pin ----
    const latitude = byId('latitude');
    const longitude = byId('longitude');
    const status = byId('map-status');
    let pin = null;

    const map = L.map('map').setView(START, 14);
    L.Icon.Default.imagePath = '/vendor/leaflet/images/';
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
        maxZoom: 19,
        attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
    }).addTo(map);

    function savePin(point) {
        latitude.value = point.lat.toFixed(6);
        longitude.value = point.lng.toFixed(6);
        status.textContent = 'Pin placed. Drag it if it is not quite right.';
        document.dispatchEvent(new Event('pin-moved'));
    }

    function placePin(point) {
        if (pin) {
            pin.setLatLng(point);
        } else {
            pin = L.marker(point, {draggable: true, alt: 'Chosen place'}).addTo(map);
            pin.on('dragend', () => savePin(pin.getLatLng()));
        }
        savePin(L.latLng(point));
    }

    if (latitude.value && longitude.value) {
        const saved = [Number(latitude.value), Number(longitude.value)];
        placePin(saved);
        map.setView(saved, 15);
    }

    map.on('click', (event) => placePin(event.latlng));
    byId('use-centre').addEventListener('click', () => placePin(map.getCenter()));

    byId('use-location').addEventListener('click', () => {
        if (!navigator.geolocation) {
            status.textContent = 'This browser cannot share your location. Please tap the map.';
            return;
        }
        status.textContent = 'Finding you...';
        navigator.geolocation.getCurrentPosition((position) => {
            const here = [position.coords.latitude, position.coords.longitude];
            map.setView(here, 16);
            placePin(here);
        }, () => {
            status.textContent = 'We could not get your location. Please tap the map.';
        }, {enableHighAccuracy: true, timeout: 10000});
    });

    byId('report-form').addEventListener('submit', (event) => {
        if (!latitude.value) {
            event.preventDefault();
            status.textContent = 'Please mark the place on the map before saving.';
            byId('map').scrollIntoView({block: 'center'});
        }
    });

    // ---- Photo preview ----
    const photo = byId('photo');
    const preview = byId('photo-preview');
    const photoError = byId('photo-error');

    photo.addEventListener('change', () => {
        const file = photo.files[0];
        URL.revokeObjectURL(preview.src);
        preview.hidden = true;
        photoError.textContent = '';
        if (!file) {
            return;
        }
        if (file.size > MAX_PHOTO_BYTES) {
            photoError.textContent = 'This photo is larger than 12 MB. Please choose a smaller one.';
            photo.value = '';
            return;
        }
        preview.src = URL.createObjectURL(file);
        preview.hidden = false;
    });

    // ---- Found form only ----
    const placeField = byId('place-field');
    if (placeField) {
        const ways = document.querySelectorAll('input[name="returnWay"]');
        const showPlace = () => {
            const chosen = document.querySelector('input[name="returnWay"]:checked');
            const left = Boolean(chosen) && chosen.value === 'SAFE_PLACE';
            placeField.hidden = !left;
            byId('placeNote').required = left;
        };
        ways.forEach((way) => way.addEventListener('change', showPlace));
        showPlace();

        const category = byId('category');
        const showAdvice = () => {
            byId('police-advice').hidden = category.selectedOptions[0].dataset.police !== 'true';
        };
        category.addEventListener('change', showAdvice);
        showAdvice();

        // Nearby safe places. The form works without them.
        const nearby = byId('nearby');
        const list = byId('nearby-list');
        const showNearby = async () => {
            if (!latitude.value) {
                return;
            }
            const asked = latitude.value + ',' + longitude.value;
            const query = new URLSearchParams({latitude: latitude.value, longitude: longitude.value});
            let places = [];
            try {
                const response = await fetch('/safe-places?' + query);
                places = response.ok ? await response.json() : [];
            } catch (error) {
                places = [];
            }
            if (asked !== latitude.value + ',' + longitude.value) {
                return; // the pin has moved since we asked
            }
            list.replaceChildren(...places.map((place) => {
                const button = document.createElement('button');
                button.type = 'button';
                button.className = 'button small';
                button.textContent = place.name + ' (' + place.type + ', ' + place.km.toFixed(1) + ' km)';
                button.addEventListener('click', () => {
                    byId('placeNote').value = place.name + ' (' + place.type + ')';
                });
                const row = document.createElement('li');
                row.append(button);
                return row;
            }));
            nearby.hidden = places.length === 0;
        };
        document.addEventListener('pin-moved', showNearby);
        showNearby();
    }
})();
