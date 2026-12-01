package com.oss.project.web;

import com.oss.project.link.WeatherLink;
import com.oss.project.model.City;
import com.oss.project.model.WeatherCondition;
import com.oss.project.model.WeatherForecast;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * The sender page (issue #19): the sender picks a city and gets a shareable link.
 *
 * The weather is still fake. Later, the real weather API (#18) replaces {@link #fakeForecast}.
 */
@Controller
public class SenderController {

    // Forecast dates are always Korea time, whatever time zone the server uses.
    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

    @GetMapping("/")
    public String showForm(Model model) {
        model.addAttribute("cities", City.values());
        return "sender";
    }

    @PostMapping("/")
    public String createLink(@RequestParam(required = false) String city, Model model) {
        model.addAttribute("cities", City.values());
        model.addAttribute("selectedCity", city);

        City selected;
        try {
            // A missing or unsupported city code both end up here.
            selected = City.fromCode(city);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", "도시를 먼저 골라 주세요.");
            return "sender";
        }

        // TODO(#18): when the real API client exists, catch its failure here and show
        // "내일 날씨를 가져오지 못했어요. 잠시 후 다시 시도해 주세요." through the same "error" slot.
        WeatherForecast forecast = fakeForecast(selected);
        model.addAttribute("link", shareableLink(forecast));
        // The four weather codes are also the dragon image names (static/images/dragons/<code>.png),
        // so the sender can preview the brother who will deliver this link.
        model.addAttribute("dragon", forecast.condition().getCode());
        return "sender";
    }

    // TODO(#18): replace with the forecast from the weather API client.
    private WeatherForecast fakeForecast(City city) {
        LocalDate tomorrow = LocalDate.now(KOREA).plusDays(1);
        return new WeatherForecast(tomorrow, city, WeatherCondition.RAINY, 3, 9);
    }

    // WeatherLink.create gives "/view?city=...". The sender needs the full address to share,
    // and the same code gives localhost:8080 now and the real address after deployment.
    private String shareableLink(WeatherForecast forecast) {
        return ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString()
                + WeatherLink.create(forecast);
    }
}
