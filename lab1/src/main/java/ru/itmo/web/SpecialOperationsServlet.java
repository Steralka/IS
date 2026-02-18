package ru.itmo.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.inject.Inject;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ru.itmo.service.CityService;
import ru.itmo.websocket.UpdatesEndpoint;

import java.io.IOException;
import java.util.Map;

@WebServlet(name = "SpecialOperationsServlet", urlPatterns = "/api/special")
public class SpecialOperationsServlet extends HttpServlet {

    @Inject
    private CityService cityService;

    private final ObjectMapper mapper;

    public SpecialOperationsServlet() {
        mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        String op = req.getParameter("op");
        if (op == null) {
            resp.setStatus(400);
            mapper.writeValue(resp.getWriter(), Map.of("error", "Параметр op обязателен"));
            return;
        }
        try {
            switch (op) {
                case "minId" -> mapper.writeValue(resp.getWriter(), cityService.anyWithMinId());
                case "maxCapital" -> mapper.writeValue(resp.getWriter(), cityService.anyWithMaxCapital());
                case "countByGovernor" -> {
                    String name = req.getParameter("name");
                    long count = cityService.countByGovernorName(name);
                    mapper.writeValue(resp.getWriter(), Map.of("count", count));
                }
                default -> {
                    resp.setStatus(400);
                    mapper.writeValue(resp.getWriter(), Map.of("error", "Неизвестная операция op=" + op));
                }
            }
        } catch (Exception e) {
            resp.setStatus(400);
            mapper.writeValue(resp.getWriter(), Map.of("error", e.getMessage()));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        String op = req.getParameter("op");
        if (op == null) {
            resp.setStatus(400);
            mapper.writeValue(resp.getWriter(), Map.of("error", "Параметр op обязателен"));
            return;
        }

        try {
            switch (op) {
                case "relocate" -> {
                    Long id1 = parseLong(req.getParameter("id1"), "id1");
                    Long id2 = parseLong(req.getParameter("id2"), "id2");
                    String message = cityService.relocatePopulation(id1, id2);
                    UpdatesEndpoint.broadcast("citiesChanged");
                    mapper.writeValue(resp.getWriter(), Map.of("message", message));
                }
                case "relocateHalfCapital" -> {
                    String message = cityService.relocateHalfOfCapitalToThreeMin();
                    UpdatesEndpoint.broadcast("citiesChanged");
                    mapper.writeValue(resp.getWriter(), Map.of("message", message));
                }
                default -> {
                    resp.setStatus(400);
                    mapper.writeValue(resp.getWriter(), Map.of("error", "Неизвестная операция op=" + op));
                }
            }
        } catch (Exception e) {
            resp.setStatus(400);
            mapper.writeValue(resp.getWriter(), Map.of("error", e.getMessage()));
        }
    }

    private static Long parseLong(String raw, String field) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Параметр " + field + " обязателен");
        }
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Некорректный " + field);
        }
    }
}
