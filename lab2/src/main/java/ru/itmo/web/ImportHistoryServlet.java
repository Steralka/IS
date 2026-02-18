package ru.itmo.web;

import jakarta.inject.Inject;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import ru.itmo.model.ImportOperation;
import ru.itmo.model.User;
import ru.itmo.db.ImportOperationRepository;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@WebServlet(name = "ImportHistoryServlet", urlPatterns = "/api/import-history/*")
public class ImportHistoryServlet extends HttpServlet {

    @Inject
    private ImportOperationRepository importOpRepo;

    private final ObjectMapper mapper;

    public ImportHistoryServlet() {
        mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        String path = req.getPathInfo();

        try {
            User currentUser = (User) req.getAttribute("currentUser");
            if (currentUser == null) {
                resp.setStatus(401);
                mapper.writeValue(resp.getWriter(), Map.of("error", "Пользователь не авторизован"));
                return;
            }

            List<ImportOperation> operations;

            if (path == null || path.equals("/") || path.isBlank()) {
                // Get history based on user role
                if (currentUser.getRole() == User.Role.ADMIN) {
                    // Admin sees all operations
                    operations = importOpRepo.findAll();
                } else {
                    // Regular user sees only their operations
                    operations = importOpRepo.findByUser(currentUser);
                }
                mapper.writeValue(resp.getWriter(), operations);
            } else {
                try {
                    Long id = Long.parseLong(path.substring(1));
                    ImportOperation op = importOpRepo.findById(id);
                    if (op == null) {
                        resp.setStatus(404);
                        mapper.writeValue(resp.getWriter(), Map.of("error", "Операция импорта не найдена"));
                        return;
                    }
                    
                    // Check authorization
                    if (currentUser.getRole() != User.Role.ADMIN && 
                        !op.getUser().getId().equals(currentUser.getId())) {
                        resp.setStatus(403);
                        mapper.writeValue(resp.getWriter(), Map.of("error", "Доступ запрещен"));
                        return;
                    }
                    
                    mapper.writeValue(resp.getWriter(), op);
                } catch (NumberFormatException e) {
                    resp.setStatus(400);
                    mapper.writeValue(resp.getWriter(), Map.of("error", "Неверный ID операции"));
                }
            }
        } catch (Exception e) {
            resp.setStatus(400);
            mapper.writeValue(resp.getWriter(), Map.of("error", e.getMessage()));
        }
    }
}
