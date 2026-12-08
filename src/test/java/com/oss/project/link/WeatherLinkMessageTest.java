package com.oss.project.link;

import com.oss.project.model.City;
import com.oss.project.model.WeatherCondition;
import com.oss.project.model.WeatherForecast;
import org.junit.jupiter.api.Test;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Tests for the optional personalized message in a weather link (#34).
class WeatherLinkMessageTest {

private static final WeatherForecast FORECAST =
  new WeatherForecast(LocalDate.of(2026, 11, 21), City.SEOUL, WeatherCondition.RAINY, 3, 9);

// Reads a link the way Spring does when it is opened: split at & and =, then decode %XX.
private static Map<String, String> valuesOf(String link) {
  Map<String, String> values = new HashMap<>();
  String query = link.substring(link.indexOf('?') + 1);
  for (String pair : query.split("&")) {
    int equals = pair.indexOf('=');
    values.put(pair.substring(0, equals),
               URLDecoder.decode(pair.substring(equals + 1), StandardCharsets.UTF_8));
  }
  return values;
}

// ---------- A link without a message works exactly as before ----------

@Test
  void noMessageGivesTheSameLinkAsBefore() {
    String before = WeatherLink.create(FORECAST);
    assertEquals(before, WeatherLink.create(FORECAST, null));
    assertEquals(before, WeatherLink.create(FORECAST, ""));
    assertEquals(before, WeatherLink.create(FORECAST, "   "));
  }

@Test
  void linkWithoutMessageHasNoMsgValueAndReadsAsEmpty() {
    String link = WeatherLink.create(FORECAST);
    assertFalse(link.contains("msg="));
    assertEquals("", WeatherLink.readMessage(valuesOf(link)));
    assertEquals("", WeatherLink.readMessage(new HashMap<>()));
  }

@Test
  void linkWithoutMessageStillReadsAsTheSameForecast() {
    assertEquals(FORECAST, WeatherLink.read(valuesOf(WeatherLink.create(FORECAST, null))));
  }

// ---------- Round trip: a Korean message with &, = and # comes back unchanged ----------

@Test
  void koreanMessageWithSpecialCharactersComesBackUnchanged() {
    String message = "우산 꼭 챙겨! A&B=C #1";
    String link = WeatherLink.create(FORECAST, message);

  // & = # are encoded, so they cannot cut the message or the link in pieces
  assertFalse(link.contains("#"));
    assertEquals(message, WeatherLink.readMessage(valuesOf(link)));
  }

@Test
  void messageDoesNotChangeTheOtherLinkValues() {
    String link = WeatherLink.create(FORECAST, "우산 꼭 챙겨! A&B=C #1");
    assertEquals(FORECAST, WeatherLink.read(valuesOf(link)));
  }

// ---------- The 40 character limit ----------

@Test
  void messageOfExactlyFortyCharactersIsAllowed() {
    String message = "가".repeat(WeatherLink.MAX_MESSAGE_LENGTH);
    assertFalse(WeatherLink.isTooLong(message));
    assertEquals(message, WeatherLink.readMessage(valuesOf(WeatherLink.create(FORECAST, message))));
  }

@Test
  void messageOfFortyOneCharactersIsTooLong() {
    assertTrue(WeatherLink.isTooLong("가".repeat(WeatherLink.MAX_MESSAGE_LENGTH + 1)));
  }

@Test
  void tooLongMessageInAnEditedLinkIsCutToTheLimit() {
    Map<String, String> values = valuesOf(WeatherLink.create(FORECAST));
    values.put("msg", "가".repeat(60));
    assertEquals("가".repeat(WeatherLink.MAX_MESSAGE_LENGTH), WeatherLink.readMessage(values));
  }

// ---------- The message is kept to one clean line ----------

@Test
  void messageIsCleanedToOneLine() {
    assertEquals("a b", WeatherLink.normalizeMessage("  a\n  b  "));
    assertEquals("", WeatherLink.normalizeMessage(null));
  }
}
