# World Window

An Android app that lets you explore countries through local radio, international news, country photos and weather.

## Features
- Search countries using REST Countries (country names use Persian translations when available).
- Read news collected by GDELT.
- Translate headlines into Persian on-device with Google ML Kit. Persian (fa) is supported. Translation models are downloaded on first use; later translations work offline. The first download can be about 30 MB per source language.
- Listen to internet radio stations from Radio Browser, including background playback and a media notification.
- Browse country and capital photos from Wikimedia Commons. The app displays creator/license details when the Commons metadata provides them.
- View current capital weather from Open-Meteo.

## Free services
- REST Countries: https://restcountries.com/
- GDELT: https://www.gdeltproject.org/
- Radio Browser: https://www.radio-browser.info/
- Wikimedia Commons API: https://commons.wikimedia.org/w/api.php
- Open-Meteo: https://open-meteo.com/
- Google ML Kit on-device translation: https://developers.google.com/ml-kit/language/translation/android

The app does not require API keys. Public services can apply fair-use limits or temporary availability restrictions. Radio station streams are hosted by third parties and can be offline or geo-restricted.

## Build
Requires JDK 17, Android SDK 35 and Gradle 8.9.

    gradle -p world-window assembleDebug

GitHub Actions builds WorldWindow-debug.apk when this branch is updated. Download it from the world-window-debug-apk artifact on the workflow run.

## Image and news notes
News coverage depends on the source-country metadata returned by GDELT. When an article has no social image, the app searches Wikimedia Commons using the headline; if it finds no matching image, the country slideshow remains the fallback. Wikimedia images may have different reuse terms, so check the displayed credit/license before reusing them outside the app.
