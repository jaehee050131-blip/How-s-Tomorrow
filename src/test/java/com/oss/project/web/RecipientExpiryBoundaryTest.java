package com.oss.project.web;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

// The recipient page with its clock stopped at a chosen Korea time, on a server that runs in UTC (#35).
class RecipientExpiryBoundaryTest {

    private static final URI NOV_21_LINK =
            URI.create("/view?city=seoul&date=2026-11-21&weather=sunny&min=3&max=9");

    private static MockMvc recipientPageAt(String koreaTime) {
        Instant instant = OffsetDateTime.parse(koreaTime + "+09:00").toInstant();
        Clock utcServer = Clock.fixed(instant, ZoneOffset.UTC);
        return MockMvcBuilders.standaloneSetup(new RecipientController(utcServer))
                .setViewResolvers(new InternalResourceViewResolver("/templates/", ".html"))
                .build();
    }

    @Test
    void linkStillWorksAtTheLastSecondOfItsDate() throws Exception {
        recipientPageAt("2026-11-21T23:59:59").perform(get(NOV_21_LINK))
                .andExpect(view().name("view"));
    }

    @Test
    void linkExpiresAtMidnightAfterItsDate() throws Exception {
        recipientPageAt("2026-11-22T00:00:00").perform(get(NOV_21_LINK))
                .andExpect(view().name("expired"));
    }
}