package com.oss.project.web;

import com.oss.project.link.WeatherLink;
import com.oss.project.model.WeatherCondition;
import com.oss.project.model.WeatherForecast;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

/**
 * What happens when someone opens a link (issues #14, #16, #20):
 * an unreadable link shows the invalid-link page, a link past its date shows the expired page,
 * and every other link shows the weather with its dragon brother.
 */
@Controller
public class RecipientController {

    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("M월 d일 (E)", Locale.KOREAN);

    @GetMapping("/view")
    public String view(@RequestParam Map<String, String> linkValues, Model model) {
        WeatherForecast forecast;
        try {
            forecast = WeatherLink.read(linkValues);
        } catch (IllegalArgumentException e) {
            // Missing value, unknown city or weather, a bad date or number, minimum above maximum.
            return "invalid";
        }

        if (isExpired(forecast)) {
            return "expired";
        }

        WeatherCondition condition = forecast.condition();
        model.addAttribute("dateText", forecast.date().format(DATE));
        model.addAttribute("cityName", forecast.city().getKoreanName());
        model.addAttribute("weatherName", weatherName(condition));
        model.addAttribute("minTemp", forecast.minTemp());
        model.addAttribute("maxTemp", forecast.maxTemp());
        // The weather code is also the dragon image name: static/images/dragons/<code>.png
        model.addAttribute("dragon", condition.getCode());
        model.addAttribute("line", dragonLine(condition));
        // The sender's optional message. Empty when the link has none.
        model.addAttribute("message", WeatherLink.readMessage(linkValues));
        return "view";
    }

    // The pages can also be opened directly.
    @GetMapping("/expired")
    public String expired() {
        return "expired";
    }

    @GetMapping("/invalid")
    public String invalid() {
        return "invalid";
    }

    // A link works until the end of its forecast date in Korea time.
    // TODO(#16): move this into the expiry check once that issue is done.
    private static boolean isExpired(WeatherForecast forecast) {
        return LocalDate.now(KOREA).isAfter(forecast.date());
    }

    // A switch over the enum: adding a fifth weather condition will not compile until it has a name.
    private static String weatherName(WeatherCondition condition) {
        return switch (condition) {
            case SUNNY -> "맑음";
            case CLOUDY -> "흐림";
            case RAINY -> "비";
            case SNOWY -> "눈";
        };
    }

    // The short line each dragon brother says. Only the rainy one comes from the issue; the team can change the rest.
    private static String dragonLine(WeatherCondition condition) {
        return switch (condition) {
            case SUNNY -> "맑은 날이에용! 좋은 하루 보내용";
            case CLOUDY -> "구름이 많아용. 겉옷 하나 챙겨용";
            case RAINY -> "우산 꼭 챙겨용!";
            case SNOWY -> "눈이 와용! 따뜻하게 입고 조심해용";
        };
    }
}
