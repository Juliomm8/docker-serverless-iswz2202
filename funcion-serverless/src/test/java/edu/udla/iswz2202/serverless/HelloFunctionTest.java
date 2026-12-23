package edu.udla.iswz2202.serverless;

import com.microsoft.azure.functions.HttpRequestMessage;
import com.microsoft.azure.functions.HttpResponseMessage;
import com.microsoft.azure.functions.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HelloFunctionTest {

    @Mock
    private HttpRequestMessage<Optional<String>> request;

    @Mock
    private HttpResponseMessage.Builder responseBuilder;

    @Mock
    private HttpResponseMessage response;

    private HelloFunction function;

    @BeforeEach
    void setUp() {
        function = new HelloFunction();
        when(request.createResponseBuilder(HttpStatus.OK)).thenReturn(responseBuilder);
        when(responseBuilder.header(anyString(), anyString())).thenReturn(responseBuilder);
        when(responseBuilder.body(anyString())).thenReturn(responseBuilder);
        when(responseBuilder.build()).thenReturn(response);
    }

    @Test
    void shouldGreetAnaAsJson() {
        assertGreeting(Map.of("name", "Ana"), "{\"message\":\"Hola Ana desde una función\"}");
    }

    @Test
    void shouldGreetJulioAsJson() {
        assertGreeting(Map.of("name", "Julio"), "{\"message\":\"Hola Julio desde una función\"}");
    }

    @Test
    void shouldUseDefaultNameWhenNameIsMissing() {
        assertGreeting(Map.of(), "{\"message\":\"Hola mundo desde una función\"}");
    }

    @Test
    void shouldUseDefaultNameWhenNameIsBlank() {
        assertGreeting(Map.of("name", ""), "{\"message\":\"Hola mundo desde una función\"}");
    }

    private void assertGreeting(Map<String, String> queryParameters, String expectedJson) {
        when(request.getQueryParameters()).thenReturn(queryParameters);

        HttpResponseMessage actualResponse = function.run(request);

        assertSame(response, actualResponse);
        verify(request).createResponseBuilder(HttpStatus.OK);
        verify(responseBuilder).header("Content-Type", "application/json; charset=utf-8");
        verify(responseBuilder).body(expectedJson);
        verify(responseBuilder).build();
    }
}
