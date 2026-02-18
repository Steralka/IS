package ru.itmo.web;

import jakarta.inject.Inject;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import ru.itmo.model.ImportOperation;
import ru.itmo.model.User;
import ru.itmo.service.ImportService;
import ru.itmo.service.UserService;

import java.io.IOException;
import jakarta.servlet.ServletException;
import java.util.Map;

@WebServlet(name = "ImportServlet", urlPatterns = "/api/import/*")
@MultipartConfig(maxFileSize = 10485760, maxRequestSize = 10485760)
public class ImportServlet extends HttpServlet {

    @Inject
    private ImportService importService;

    @Inject
    private UserService userService;

    private final ObjectMapper mapper;

    public ImportServlet() {
        mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException, ServletException {
        resp.setContentType("application/json; charset=UTF-8");
        String path = req.getPathInfo();

        try {
            User currentUser = (User) req.getAttribute("currentUser");
            if (currentUser == null) {
                resp.setStatus(401);
                mapper.writeValue(resp.getWriter(), Map.of("error", "Пользователь не авторизован"));
                return;
            }

            if (path == null || path.equals("/") || path.equals("/upload")) {
                // Handle file upload
                Part filePart = req.getPart("file");
                if (filePart == null || filePart.getSize() == 0) {
                    resp.setStatus(400);
                    mapper.writeValue(resp.getWriter(), Map.of("error", "Файл не выбран"));
                    return;
                }

                ImportOperation operation = importService.importCities(filePart.getInputStream(), currentUser);
                mapper.writeValue(resp.getWriter(), operation);
            } else {
                resp.setStatus(404);
                mapper.writeValue(resp.getWriter(), Map.of("error", "Неверный путь запроса"));
            }
        } catch (Exception e) {
            resp.setStatus(400);
            mapper.writeValue(resp.getWriter(), Map.of("error", e.getMessage()));
        }
    }
}
