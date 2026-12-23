package edu.udla.iswz2202.dockermicroservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HelloController.class)
class HelloControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldGreetAnaAsJson() throws Exception {
        assertGreeting(get("/hello").queryParam("name", "Ana"), "Hola Ana desde Docker");
    }

    @Test
    void shouldGreetJulioAsJson() throws Exception {
        assertGreeting(get("/hello").queryParam("name", "Julio"), "Hola Julio desde Docker");
    }

    @Test
    void shouldUseDefaultNameAsJson() throws Exception {
        assertGreeting(get("/hello"), "Hola mundo desde Docker");
    }

    private void assertGreeting(MockHttpServletRequestBuilder request, String expectedMessage) throws Exception {
        mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("{\"message\":\"" + expectedMessage + "\"}", JsonCompareMode.STRICT));
    }
}
