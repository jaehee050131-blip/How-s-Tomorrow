package com.oss.project.web;
import com.oss.project.model.City;
import com.oss.project.model.WeatherCondition;
import com.oss.project.model.WeatherForecast;
import com.oss.project.weather.WeatherForecastService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.net.URI;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.containsString;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class RecipientControllerTest {

    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

    @Autowired
    private MockMvc mockMvc;

    // The trip test makes a link on the sender page. Without this mock it would call the real Open-Meteo API.
    @MockitoBean
    private WeatherForecastService weatherService;

    private static String today() {
        return LocalDate.now(KOREA).toString();
    }

    private static String tomorrow() {
        return LocalDate.now(KOREA).plusDays(1).toString();
    }

    private static String link(String city, String date, String weather, String min, String max) {
        return "/view?city=" + city + "&date=" + date + "&weather=" + weather + "&min=" + min + "&max=" + max;
    }

    // ---------- the recipient page ----------

    @Test
    void recipientPageShowsCityWeatherTemperaturesAndDragon() throws Exception {
        mockMvc.perform(get(URI.create(link("busan", tomorrow(), "rainy", "-2", "9"))))
                .andExpect(status().isOk())
                .andExpect(view().name("view"))
                .andExpect(content().string(containsString("부산")))
                .andExpect(content().string(containsString("최저")))
                .andExpect(content().string(containsString("-2°")))
                .andExpect(content().string(containsString("최고")))
                .andExpect(content().string(containsString("9°")))
                .andExpect(content().string(containsString("/images/dragons/rainy.png")));
    }

    // Each of the four brothers has its own image and its own line.
    @ParameterizedTest
    @CsvSource({
            "sunny,  맑음, 맑은 날이에용! 좋은 하루 보내용",
            "cloudy, 흐림, 구름이 많아용. 겉옷 하나 챙겨용",
            "rainy,  비,   우산 꼭 챙겨용!",
            "snowy,  눈,   눈이 와용! 따뜻하게 입고 조심해용"
    })
    void eachDragonBrotherHasItsOwnImageAndLine(String code, String weatherName, String line) throws Exception {
        mockMvc.perform(get(URI.create(link("seoul", tomorrow(), code, "3", "9"))))
                .andExpect(status().isOk())
                .andExpect(view().name("view"))
                .andExpect(content().string(containsString("/images/dragons/" + code + ".png")))
                .andExpect(content().string(containsString(weatherName)))
                .andExpect(content().string(containsString(line)));
    }

    // ---------- expiry: a link works until the end of its date (Korea time) ----------

    @Test
    void linkForTodayStillWorks() throws Exception {
        mockMvc.perform(get(URI.create(link("seoul", today(), "sunny", "3", "9"))))
                .andExpect(status().isOk())
                .andExpect(view().name("view"));
    }

    @Test
    void linkForYesterdayIsExpired() throws Exception {
        String yesterday = LocalDate.now(KOREA).minusDays(1).toString();
        mockMvc.perform(get(URI.create(link("seoul", yesterday, "sunny", "3", "9"))))
                .andExpect(status().isOk())
                .andExpect(view().name("expired"))
                .andExpect(content().string(containsString("만료된 링크예요")));
    }

    // ---------- invalid links ----------

    @ParameterizedTest
    @CsvSource({
            "/view",                                                          // no values at all
            "/view?city=seoul&weather=rainy&min=3&max=9",                     // date missing
            "/view?city=tokyo&date=2099-01-01&weather=rainy&min=3&max=9",     // unknown city
            "/view?city=seoul&date=2099-01-01&weather=foggy&min=3&max=9",     // unknown weather
            "/view?city=seoul&date=tomorrow&weather=rainy&min=3&max=9",       // date is not a date
            "/view?city=seoul&date=2099-01-01&weather=rainy&min=cold&max=9",  // temperature is not a number
            "/view?city=seoul&date=2099-01-01&weather=rainy&min=12&max=9"     // minimum above maximum
    })
    void brokenLinksShowTheInvalidLinkPage(String brokenLink) throws Exception {
        mockMvc.perform(get(URI.create(brokenLink)))
                .andExpect(status().isOk())
                .andExpect(view().name("invalid"))
                .andExpect(content().string(containsString("오류가 발생했어요")))
                .andExpect(content().string(containsString("/images/dragons/black.png")));
    }

    // ---------- the whole trip: make a link on the sender page, open it on the recipient page ----------

    @Test
    void linkMadeOnTheSenderPageOpensOnTheRecipientPage() throws Exception {
        when(weatherService.fetchTomorrow(City.DAEGU)).thenReturn(new WeatherForecast(
                LocalDate.now(KOREA).plusDays(1), City.DAEGU, WeatherCondition.CLOUDY, 1, 8));        
String senderHtml = mockMvc.perform(post("/").param("city", "daegu"))
                .andReturn().getResponse().getContentAsString();

        Matcher matcher = Pattern.compile("value=\"([^\"]*/view\\?[^\"]*)\"").matcher(senderHtml);
        assertTrue(matcher.find(), "the sender page should show a link");
        String madeLink = matcher.group(1).replace("&amp;", "&");

        mockMvc.perform(get(URI.create(madeLink)))
                .andExpect(status().isOk())
                .andExpect(view().name("view"))
                .andExpect(content().string(containsString("대구")));
    }

    // ---------- the pages can also be opened directly ----------

    @Test
    void expiredPageShowsItsOwnMessage() throws Exception {
        mockMvc.perform(get("/expired"))
                .andExpect(status().isOk())
                .andExpect(view().name("expired"))
                .andExpect(content().string(containsString("만료된 링크예요")));
    }

    @Test
    void invalidLinkPageShowsItsOwnMessage() throws Exception {
        mockMvc.perform(get("/invalid"))
                .andExpect(status().isOk())
                .andExpect(view().name("invalid"))
                .andExpect(content().string(containsString("오류가 발생했어요")))
                .andExpect(content().string(containsString("/images/dragons/black.png")));
    }

    @Test
    void recipientPageCreditsOpenMeteo() throws Exception {
        mockMvc.perform(get(URI.create(link("seoul", tomorrow(), "sunny", "3", "9"))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Weather data by Open-Meteo.com")))
                .andExpect(content().string(containsString("https://open-meteo.com/")));
    }
}
