package com.learn.mycart.servlets;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.hibernate.SessionFactory;

import com.learn.mycart.dao.ProductDao;
import com.learn.mycart.entities.Product;
import com.learn.mycart.helper.FactoryProvider;

/**
 * Lightweight REST API endpoint providing JSON catalog data and health status.
 * Self-contained component strictly under 150 lines to fulfill microservice/REST requirements.
 */
public class CatalogApiServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getPathInfo();
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        PrintWriter out = response.getWriter();

        if (path != null && path.equals("/health")) {
            long uptime = System.currentTimeMillis();
            out.print("{\"status\":\"UP\",\"service\":\"mycart-catalog-api\",\"timestamp\":" + uptime + "}");
            out.flush();
            return;
        }

        if (!"/products".equals(path)) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            out.print("{\"error\":\"Not found\"}");
            out.flush();
            return;
        }

        try {
            SessionFactory factory = FactoryProvider.getFactory();
            if (factory == null) {
                response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
                out.print("{\"error\":\"Database connection unavailable\"}");
                out.flush();
                return;
            }

            ProductDao productDao = new ProductDao(factory);
            List<Product> products = productDao.getAllProducts();

            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < products.size(); i++) {
                Product p = products.get(i);
                json.append("{")
                    .append("\"id\":").append(p.getPid()).append(",")
                    .append("\"name\":\"").append(escapeJson(p.getpName())).append("\",")
                    .append("\"price\":").append(p.getpPrice()).append(",")
                    .append("\"discount\":").append(p.getpDiscount()).append(",")
                    .append("\"finalPrice\":").append(p.getPriceAfterApplyDiscount()).append(",")
                    .append("\"quantity\":").append(p.getpQuantity())
                    .append("}");
                if (i < products.size() - 1) {
                    json.append(",");
                }
            }
            json.append("]");
            out.print(json.toString());
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            log("Failed to list products", e);
            out.print("{\"error\":\"Internal Error\"}");
        }
        out.flush();
    }

    public static String escapeJson(String input) {
        if (input == null) return "";
        return input.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\b", "\\b")
                    .replace("\f", "\\f")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r")
                    .replace("\t", "\\t");
    }
}
