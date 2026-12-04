package com.oss.project.web;

import com.oss.project.model.City;
import com.oss.project.model.WeatherCondition;
import com.oss.project.model.WeatherForecast;
import com.oss.project.weather.WeatherForecastService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClientException;

import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class SenderControllerTest {

    private static final LocalDate TOMORROW = LocalDate.of(2026, 12, 5);
    private static final String WEATHER_ERROR = "내일 날씨를 가져오지 못했어요. 잠시 후 다시 시도해 주세요.";

    @Autowired
    private MockMvc mockMvc;

    // Tests never call the real Open-Meteo API: each test decides what the weather service returns.
    @MockitoBean
    private WeatherForecastService weatherService;

    @Test
    void senderPageLoads() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("sender"))
                .andExpect(content().string(containsString("내일 어때용?")))
                .andExpect(content().string(containsString("링크 만들기")));
    }

    @Test
    void senderPageShowsAllFourDragonBrothers() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andReturn().getResponse().getContentAsString();

        for (String name : new String[] {"sunny", "cloudy", "rainy", "snowy"}) {
            org.junit.jupiter.api.Assertions.assertTrue(
                    html.contains("/images/dragons/" + name + ".png"),
                    "missing dragon image: " + name);
        }
    }

    @Test
    void cityListShowsOnlySupportedCities() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andReturn().getResponse().getContentAsString();

        for (City city : City.values()) {
            org.junit.jupiter.api.Assertions.assertTrue(
                    html.contains("value=\"" + city.getCode() + "\""),
                    "missing city: " + city.getCode());
        }
        // 7 supported cities + the placeholder option
        org.junit.jupiter.api.Assertions.assertEquals(
                City.values().length + 1,
                html.split("<option", -1).length - 1);
    }

    @Test
    void createLinkShowsLinkAndCopyButton() throws Exception {
        when(weatherService.fetchTomorrow(City.SEOUL))
                .thenReturn(new WeatherForecast(TOMORROW, City.SEOUL, WeatherCondition.RAINY, 3, 9));

        mockMvc.perform(post("/").param("city", "seoul"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/view?city=seoul&amp;date=")))
                .andExpect(content().string(containsString("weather=rainy")))
                // the preview shows the dragon of the weather in the link
                .andExpect(content().string(containsString("/images/dragons/rainy.png")))
                .andExpect(content().string(containsString("복사")));
    }

    @Test
    void missingCityShowsFriendlyMessageAndNoLink() throws Exception {
        mockMvc.perform(post("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("도시를 먼저 골라 주세요.")))
                .andExpect(content().string(not(containsString("/view?"))));
    }

    @Test
    void unsupportedCityShowsFriendlyMessageAndNoLink() throws Exception {
        mockMvc.perform(post("/").param("city", "tokyo"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("도시를 먼저 골라 주세요.")))
                .andExpect(content().string(not(containsString("/view?"))));
    }

    @Test
    void createLinkUsesTheForecastFromTheWeatherService() throws Exception {
        when(weatherService.fetchTomorrow(City.BUSAN))
                .thenReturn(new WeatherForecast(TOMORROW, City.BUSAN, WeatherCondition.SNOWY, -7, -1));

        mockMvc.perform(post("/").param("city", "busan"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/view?city=busan&amp;date=2026-12-05")))
                .andExpect(content().string(containsString("weather=snowy&amp;min=-7&amp;max=-1")))
                .andExpect(content().string(containsString("/images/dragons/snowy.png")));
    }

    @Test
    void weatherApiFailureShowsMessageAndNoLink() throws Exception {
        when(weatherService.fetchTomorrow(City.SEOUL))
                .thenThrow(new RestClientException("Open-Meteo did not answer"));

        mockMvc.perform(post("/").param("city", "seoul"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(WEATHER_ERROR)))
                .andExpect(content().string(not(containsString("/view?"))));
    }

    @Test
    void unusableForecastShowsMessageAndNoLink() throws Exception {
        when(weatherService.fetchTomorrow(City.SEOUL))
                .thenThrow(new IllegalArgumentException("Unknown weather code: 4"));

        mockMvc.perform(post("/").param("city", "seoul"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(WEATHER_ERROR)))
                .andExpect(content().string(not(containsString("/view?"))));
    }

    @Test
    void missingCityDoesNotCallTheWeatherService() throws Exception {
        mockMvc.perform(post("/"));
        verifyNoInteractions(weatherService);
    }
}