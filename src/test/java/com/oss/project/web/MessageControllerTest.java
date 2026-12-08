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

import java.net.URI;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

// Tests for the optional personalized message on the sender and recipient pages (#34).
@SpringBootTest
  @AutoConfigureMockMvc
  class MessageControllerTest {

private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");
    private static final String NOTE_LABEL = "보낸 사람의 한마디";
    private static final String TOO_LONG = "메시지는 40자까지 쓸 수 있어요.";

@Autowired
    private MockMvc mockMvc;

// Tests never call the real Open-Meteo API.
@MockitoBean
    private WeatherForecastService weatherService;

private static String tomorrow() {
  return LocalDate.now(KOREA).plusDays(1).toString();
}

private void weatherIs(City city) {
  when(weatherService.fetchTomorrow(city)).thenReturn(new WeatherForecast(
    LocalDate.now(KOREA).plusDays(1), city, WeatherCondition.RAINY, 3, 9));
}

private static String recipientLink(String message) {
  return "/view?city=seoul&date=" + tomorrow() + "&weather=rainy&min=3&max=9" + message;
}

// ---------- Sender page ----------

@Test
    void senderPageHasAnOptionalMessageFieldWithTheLimit() throws Exception {
      mockMvc.perform(get("/"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("name=\"message\"")))
        .andExpect(content().string(containsString("maxlength=\"40\"")))
        .andExpect(content().string(containsString("/js/message-counter.js")));
    }

@Test
    void linkWithoutMessageHasNoMsgValue() throws Exception {
      weatherIs(City.SEOUL);
      mockMvc.perform(post("/").param("city", "seoul"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("/view?city=seoul&amp;date=")))
        .andExpect(content().string(not(containsString("msg="))));
    }

@Test
    void linkWithMessageEncodesSpecialCharacters() throws Exception {
      weatherIs(City.SEOUL);
      mockMvc.perform(post("/").param("city", "seoul").param("message", "우산 꼭 챙겨! A&B=C #1"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("&amp;msg=")))
        .andExpect(content().string(containsString("A%26B%3DC")))
        .andExpect(content().string(containsString("%231")));
    }

@Test
    void messageLongerThanFortyShowsAnErrorAndNoLink() throws Exception {
      mockMvc.perform(post("/").param("city", "seoul").param("message", "가".repeat(41)))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString(TOO_LONG)))
        .andExpect(content().string(not(containsString("/view?"))));
      verifyNoInteractions(weatherService);
    }

@Test
    void messageOfExactlyFortyIsAccepted() throws Exception {
      weatherIs(City.SEOUL);
      mockMvc.perform(post("/").param("city", "seoul").param("message", "가".repeat(40)))
        .andExpect(status().isOk())
        .andExpect(content().string(not(containsString(TOO_LONG))))
        .andExpect(content().string(containsString("&amp;msg=")));
    }

// ---------- Recipient page ----------

@Test
    void recipientPageWithoutMessageShowsNoNote() throws Exception {
      mockMvc.perform(get(URI.create(recipientLink(""))))
        .andExpect(status().isOk())
        .andExpect(view().name("view"))
        .andExpect(content().string(not(containsString(NOTE_LABEL))));
    }

@Test
    void recipientPageShowsTheMessage() throws Exception {
      mockMvc.perform(get(URI.create(recipientLink("&msg=%EC%9A%B0%EC%82%B0%20%EC%B1%99%EA%B2%A8"))))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString(NOTE_LABEL)))
        .andExpect(content().string(containsString("우산 챙겨")));
    }

@Test
    void scriptInTheMessageIsShownAsTextAndNotRun() throws Exception {
      mockMvc.perform(get(URI.create(recipientLink("&msg=%3Cscript%3Ealert(1)%3C%2Fscript%3E"))))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("&lt;script&gt;alert(1)&lt;/script&gt;")))
    .andExpect(content().string(not(containsString("<script>alert(1)</script>"))));
    }

// ---------- The whole trip ----------

@Test
    void messageMadeOnTheSenderPageShowsOnTheRecipientPage() throws Exception {
      weatherIs(City.SEOUL);
      String senderHtml = mockMvc.perform(post("/").param("city", "seoul").param("message", "우산 꼭 챙겨! A&B=C #1"))
        .andReturn().getResponse().getContentAsString();

    Matcher matcher = Pattern.compile("value=\"([^\"]*/view\\?[^\"]*)\"").matcher(senderHtml);
      assertTrue(matcher.find(), "the sender page should show a link");
      String madeLink = matcher.group(1).replace("&amp;", "&").replace("+", "%20"); // MockMvc keeps +, browsers read it as a space

    mockMvc.perform(get(URI.create(madeLink)))
      .andExpect(status().isOk())
      .andExpect(view().name("view"))
      .andExpect(content().string(containsString(NOTE_LABEL)))
      .andExpect(content().string(containsString("우산 꼭 챙겨! A&amp;B=C #1")));
    }
  }
