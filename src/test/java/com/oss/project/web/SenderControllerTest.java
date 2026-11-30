package com.oss.project.web;

import com.oss.project.model.City;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class SenderControllerTest {

    @Autowired
    private MockMvc mockMvc;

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
}
