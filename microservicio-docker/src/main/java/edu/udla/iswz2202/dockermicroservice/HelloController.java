package edu.udla.iswz2202.dockermicroservice;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    @GetMapping(value = "/hello", produces = MediaType.APPLICATION_JSON_VALUE)
    public HelloResponse sayHello(@RequestParam(name = "name", defaultValue = "mundo") String name) {
        return new HelloResponse("Hola " + name + " desde Docker");
    }
}
