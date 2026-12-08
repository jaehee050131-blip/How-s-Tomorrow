package com.oss.project.web;

import com.oss.project.link.WeatherLink;
import com.oss.project.model.City;
import com.oss.project.model.WeatherForecast;
import com.oss.project.weather.WeatherForecastService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClientException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * The sender page (issue #19): the sender picks a city and gets a shareable link
 * with tomorrow's real weather from the weather API (#18).
 */
@Controller
public class SenderController {

    private static final String WEATHER_ERROR = "내일 날씨를 가져오지 못했어요. 잠시 후 다시 시도해 주세요.";

    private final WeatherForecastService weatherService;

    public SenderController(WeatherForecastService weatherService) {
        this.weatherService = weatherService;
    }

    @GetMapping("/")
    public String showForm(Model model) {
        model.addAttribute("cities", City.values());
        return "sender";
    }

    @PostMapping("/")
    public String createLink(@RequestParam(required = false) String city,
                             @RequestParam(required = false) String message,
                             Model model) {
        model.addAttribute("cities", City.values());
        model.addAttribute("selectedCity", city);
        model.addAttribute("message", message); // keeps the text in the box after an error

        City selected;
        try {
            // A missing or unsupported city code both end up here.
            selected = City.fromCode(city);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", "도시를 먼저 골라 주세요.");
            return "sender";
        }

        String note = WeatherLink.normalizeMessage(message);
        if (WeatherLink.isTooLong(note)) {
            model.addAttribute("error", "메시지는 " + WeatherLink.MAX_MESSAGE_LENGTH + "자까지 쓸 수 있어요.");
            return "sender";
        }

        WeatherForecast forecast;
        try {
            forecast = weatherService.fetchTomorrow(selected);
        } catch (RestClientException | IllegalArgumentException e) {
            // RestClientException: Open-Meteo did not answer.
            // IllegalArgumentException: the answer could not be used (e.g. an unknown weather code).
            model.addAttribute("error", WEATHER_ERROR);
            return "sender";
        }

        model.addAttribute("link", shareableLink(forecast, note));
        // The four weather codes are also the dragon image names (static/images/dragons/<code>.png),
        // so the sender can preview the brother who will deliver this link.
        model.addAttribute("dragon", forecast.condition().getCode());
        return "sender";
    }

    // WeatherLink.create gives "/view?city=...". The sender needs the full address to share,
    // and the same code gives localhost:8080 now and the real address after deployment.
    private String shareableLink(WeatherForecast forecast, String message) {
        return ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString()
                + WeatherLink.create(forecast, message);
    }
}
