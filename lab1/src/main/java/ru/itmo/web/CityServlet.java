package ru.itmo.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.ValueInstantiationException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.inject.Inject;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ru.itmo.model.City;
import ru.itmo.service.CityService;
import ru.itmo.websocket.UpdatesEndpoint;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@WebServlet(name = "CityServlet", urlPatterns = "/api/cities/*")
public class CityServlet extends HttpServlet {

    @Inject
    private CityService cityService;

    private final ObjectMapper mapper;

    public CityServlet() {
        mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    private String formatError(Exception e) {
        if (e instanceof JsonProcessingException) {
            String msg = e.getMessage();
            
            if (msg.contains("out of range of int")) {
                return "Поле 'y' (координата Y) имеет слишком большое значение. Максимум: 2147483647";
            }
            if (msg.contains("out of range of long") && msg.contains("area")) {
                return "Поле 'area' (площадь) имеет слишком большое значение. Максимум: 9223372036854775807";
            }
            if (msg.contains("out of range of long") && msg.contains("population")) {
                return "Поле 'population' (население) имеет слишком большое значение. Максимум: 9223372036854775807";
            }
            if (msg.contains("Numeric value") && msg.contains("out of range")) {
                return "Одно из числовых полей имеет слишком большое значение. Проверьте введённые данные.";
            }
            if (msg.contains("Can not deserialize")) {
                return "Неверный формат данных. Проверьте правильность заполнения всех полей.";
            }
        }
        return e.getMessage();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        String path = req.getPathInfo();
        try {
            if (path == null || path.equals("/") || path.isBlank()) {
                List<City> list = cityService.list();
                mapper.writeValue(resp.getWriter(), list);
            } else {
                Long id = Long.parseLong(path.substring(1));
                City c = cityService.get(id);
                mapper.writeValue(resp.getWriter(), c);
            }
        } catch (Exception e) {
            resp.setStatus(400);
            mapper.writeValue(resp.getWriter(), Map.of("error", formatError(e)));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        try {
            City city = mapper.readValue(req.getInputStream(), City.class);
            City saved = cityService.create(city);
            UpdatesEndpoint.broadcast("citiesChanged");
            mapper.writeValue(resp.getWriter(), saved);
        } catch (Exception e) {
            resp.setStatus(400);
            mapper.writeValue(resp.getWriter(), Map.of("error", formatError(e)));
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        String path = req.getPathInfo();
        if (path == null || path.equals("/")) {
            resp.setStatus(400);
            mapper.writeValue(resp.getWriter(), Map.of("error", "ID обязателен в URL: /api/cities/{id}"));
            return;
        }
        try {
            Long id = Long.parseLong(path.substring(1));
            City patch = mapper.readValue(req.getInputStream(), City.class);
            City saved = cityService.update(id, patch);
            UpdatesEndpoint.broadcast("citiesChanged");
            mapper.writeValue(resp.getWriter(), saved);
        } catch (Exception e) {
            resp.setStatus(400);
            mapper.writeValue(resp.getWriter(), Map.of("error", formatError(e)));
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        String path = req.getPathInfo();
        if (path == null || path.equals("/")) {
            resp.setStatus(400);
            mapper.writeValue(resp.getWriter(), Map.of("error", "ID обязателен в URL: /api/cities/{id}"));
            return;
        }
        try {
            Long id = Long.parseLong(path.substring(1));
            cityService.delete(id);
            UpdatesEndpoint.broadcast("citiesChanged");
            mapper.writeValue(resp.getWriter(), Map.of("status", "ok"));
        } catch (Exception e) {
            resp.setStatus(400);
            mapper.writeValue(resp.getWriter(), Map.of("error", formatError(e)));
        }
    }
}
