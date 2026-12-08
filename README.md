# 내일 어때용? (How's Tomorrow?)

A web application that lets you send tomorrow's weather to someone special through a link, delivered by four cute dragon brothers.

## Purpose and Target Users

**Target users:** People who want to share tomorrow's weather with someone special,
such as a partner, a crush, or a friend they want to get closer to.

**Problem:** Sometimes you want to say, "It's going to rain tomorrow, don't forget your umbrella."
But reaching out first can feel like a burden, and a weather app screenshot or a short text
can seem low-effort and rarely starts a conversation.

**Our solution:** Pick a city and create a link. When the other person opens it,
one of four dragon brothers (sunny, cloudy, rainy, snowy) delivers tomorrow's weather,
so you can show you care without the pressure.

## Main Features

- Select a major city in South Korea (Seoul and the metropolitan cities).
- Generate a shareable link that contains tomorrow's weather at the time the link is created.
- Show the date, city, weather, and temperature when the recipient opens the link.
- Show one of four dragon brothers based on the weather (sunny, cloudy, rainy, snowy).
- Show an "expired link" page after the forecast date has passed.
- Add an optional short message (up to 40 characters) that the dragon brother delivers together with the weather.

## Example Usage

1. On November 20, select Seoul as the target city.
2. Generate the link and share it through a messenger app.
3. The recipient opens the link and sees the weather for Seoul on November 21:
   the date, weather, temperature, and the matching dragon brother.
4. If the recipient opens the link on November 22 or later,
   an "expired link" page is shown.

## Tech Stack

- Java 21
- Spring Boot (web application)
- Thymeleaf (server-side pages)
- Open-Meteo API (weather forecasts, no API key needed)
- Gradle
- JUnit 5 and Mockito (tests)
- GitHub Actions (CI)

## Setup

```bash
git clone https://github.com/jaehee050131-blip/How-s-Tomorrow.git
cd How-s-Tomorrow
```

JDK 21 is required.

## Run

Windows (PowerShell):

```powershell
.\gradlew.bat bootRun
```

Linux/macOS:

```bash
./gradlew bootRun
```

The application runs on http://localhost:8080.

## Test

Windows:

```powershell
.\gradlew.bat test
```

Linux/macOS:

```bash
./gradlew test
```

The tests do not use the internet: the weather API is replaced with test data,
so they also pass offline and in CI.

One test calls the real Open-Meteo API. It runs only when `LIVE_WEATHER_TEST` is `true`.
Add `--rerun`, because Gradle skips tests that already passed when only an environment variable changes.

Windows (PowerShell):

```powershell
$env:LIVE_WEATHER_TEST = "true"
.\gradlew.bat test --rerun
Remove-Item Env:LIVE_WEATHER_TEST
```

Linux/macOS:

```bash
LIVE_WEATHER_TEST=true ./gradlew test --rerun
```

## Current Limitations

- Weather comes from the free Open-Meteo API, which has no service guarantee,
  so creating a link can fail when the API does not answer.
- A link keeps the forecast from the moment it was created. If the forecast changes later, the link does not update.
- Only tomorrow's forecast is supported.
- The MVP supports only Seoul and the metropolitan cities in South Korea.
- A personalized message is up to 40 characters, plain text only, and is stored in the link itself. It cannot be saved separately or edited after the link is created, and it is not filtered, so anyone with the link can read it or change it by hand.
- Weather data is stored in the link itself, so someone could edit the link by hand to show incorrect weather.
- The app currently runs locally. Online deployment is planned.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) for contribution and review guidelines.

## License

This project uses the MIT License because it allows others to freely use, modify, and distribute the software while retaining the original copyright and license notice.

## Credits

- Weather data by [Open-Meteo.com](https://open-meteo.com/), licensed under
  [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
  We round temperatures to whole degrees and map weather codes to the four dragon brothers.
- Dragon brother artwork: generated with ChatGPT image generation.
- Font: Jua by Woowahan Brothers (SIL Open Font License).
