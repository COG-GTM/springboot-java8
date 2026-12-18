package aero.shopvisit.controller;

import aero.shopvisit.model.ShopVisit;
import aero.shopvisit.service.ShopVisitService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(SpringExtension.class)
@WebMvcTest(ShopVisitController.class)
class ShopVisitControllerTest {

    private static final String NEW_VISIT_JSON = "{\"id\":\"SV-24045\",\"esn\":\"ESN-900001\",\"engineModel\":\"LEAP-1B\","
            + "\"operator\":\"Northwind Regional\",\"workscope\":\"Performance restoration\",\"quoteUsd\":5100000,\"tatDays\":70}";

    private static final ShopVisit CFM = new ShopVisit("SV-24017", "ESN-956201", "CFM56-7B", "Northwind Regional",
            "Performance restoration", 4850000L, 62);
    private static final ShopVisit GE90 = new ShopVisit("SV-24031", "ESN-904377", "GE90-115B", "Fabrikam Cargo",
            "Full overhaul", 9280000L, 96);

    @Autowired
    private MockMvc mvc;

    // The application's startup runners need these; the web slice loads neither JDBC nor the price-index client.
    @MockBean
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private RestTemplate restTemplate;

    @MockBean
    private ShopVisitService shopVisitService;

    @Test
    void listsAllShopVisits() throws Exception {
        given(shopVisitService.getAllShopVisits()).willReturn(Arrays.asList(CFM, GE90));

        mvc.perform(get("/shop-visits"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("[{\"id\":\"SV-24017\",\"esn\":\"ESN-956201\",\"engineModel\":\"CFM56-7B\","
                        + "\"operator\":\"Northwind Regional\",\"workscope\":\"Performance restoration\",\"quoteUsd\":4850000,\"tatDays\":62},"
                        + "{\"id\":\"SV-24031\",\"esn\":\"ESN-904377\",\"engineModel\":\"GE90-115B\",\"operator\":\"Fabrikam Cargo\","
                        + "\"workscope\":\"Full overhaul\",\"quoteUsd\":9280000,\"tatDays\":96}]", true));
    }

    @Test
    void getsOneShopVisitById() throws Exception {
        given(shopVisitService.getShopVisit("SV-24031")).willReturn(GE90);

        mvc.perform(get("/shop-visits/SV-24031"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.engineModel").value("GE90-115B"))
                .andExpect(jsonPath("$.quoteUsd").value(9280000));
    }

    @Test
    void addsAShopVisitFromTheJsonBody() throws Exception {
        mvc.perform(post("/shop-visits").contentType(MediaType.APPLICATION_JSON).content(NEW_VISIT_JSON))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        ArgumentCaptor<ShopVisit> captor = ArgumentCaptor.forClass(ShopVisit.class);
        verify(shopVisitService).addShopVisit(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo("SV-24045");
        assertThat(captor.getValue().getEngineModel()).isEqualTo("LEAP-1B");
        assertThat(captor.getValue().getQuoteUsd()).isEqualTo(5100000L);
        assertThat(captor.getValue().getTatDays()).isEqualTo(70);
    }

    @Test
    void updatesAShopVisitById() throws Exception {
        mvc.perform(put("/shop-visits/SV-24017").contentType(MediaType.APPLICATION_JSON).content(NEW_VISIT_JSON))
                .andExpect(status().isOk());

        ArgumentCaptor<ShopVisit> captor = ArgumentCaptor.forClass(ShopVisit.class);
        verify(shopVisitService).updateShopVisit(eq("SV-24017"), captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo("SV-24045");
    }

    @Test
    void deletesAShopVisitById() throws Exception {
        mvc.perform(delete("/shop-visits/SV-24017")).andExpect(status().isOk());
        verify(shopVisitService).deleteShopVisit("SV-24017");
    }

    @Test
    void filtersQuotesAboveAThreshold() throws Exception {
        given(shopVisitService.quotesAbove(6000000L)).willReturn(Collections.singletonList(GE90));

        mvc.perform(get("/shop-visits/quote-above/6000000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("SV-24031"));
    }

    @Test
    void rejectsANonNumericThreshold() throws Exception {
        mvc.perform(get("/shop-visits/quote-above/lots")).andExpect(status().isBadRequest());
        verify(shopVisitService, never()).quotesAbove(any());
    }

    @Test
    void ranksByQuoteValue() throws Exception {
        given(shopVisitService.rankByQuoteValue()).willReturn(Arrays.asList(GE90, CFM));

        mvc.perform(get("/shop-visits/ranked"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("SV-24031"))
                .andExpect(jsonPath("$[1].id").value("SV-24017"));
        verify(shopVisitService, never()).getShopVisit(any());
    }

    @Test
    void rejectsAPostWithoutABody() throws Exception {
        mvc.perform(post("/shop-visits").contentType(MediaType.APPLICATION_JSON)).andExpect(status().isBadRequest());
    }

    @Test
    void rejectsANonJsonPost() throws Exception {
        mvc.perform(post("/shop-visits").contentType(MediaType.TEXT_PLAIN).content("SV-24045"))
                .andExpect(status().isUnsupportedMediaType());
    }
}
