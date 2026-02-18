package ru.itmo.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.inject.Inject;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ru.itmo.db.HumanRepository;

import java.io.IOException;
import java.util.Map;

@WebServlet(name = "HumanServlet", urlPatterns = "/api/humans")
public class HumanServlet extends HttpServlet {

    @Inject
    private HumanRepository repo;

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        try {
            mapper.writeValue(resp.getWriter(), repo.findAll());
        } catch (Exception e) {
            resp.setStatus(400);
            mapper.writeValue(resp.getWriter(), Map.of("error", e.getMessage()));
        }
    }
}
