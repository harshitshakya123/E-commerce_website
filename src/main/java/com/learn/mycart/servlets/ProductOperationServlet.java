package com.learn.mycart.servlets;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import javax.servlet.http.Part;

import com.learn.mycart.dao.CategoryDao;
import com.learn.mycart.dao.ProductDao;
import com.learn.mycart.entities.Category;
import com.learn.mycart.entities.Product;
import com.learn.mycart.entities.User;
import com.learn.mycart.helper.FactoryProvider;


@MultipartConfig
public class ProductOperationServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		Object current = request.getSession().getAttribute("current-user");
		if (!isAdmin(current)) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}

		String op = request.getParameter("operation");
		if (op == null) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}

		if (op.trim().equals("addCategory")) {
			String title = request.getParameter("catTitle");
			String description = request.getParameter("catDescription");
			
			
			Category category=new Category();
			category.setCategoryTitle(title);
			category.setCategoryDescriptioin(description);
			
			//category database save;
			CategoryDao categoryDao=new CategoryDao(FactoryProvider.getFactory());
			int catId=categoryDao.saveCategory(category);
			
			HttpSession httpsession= request.getSession();
			httpsession.setAttribute("message","Category added successfully:"+catId);
			response.sendRedirect("admin.jsp");
			return;
		}
		else if(op.trim().equals("addProduct"))
		{
		
			//add product
			String pName=request.getParameter("pName");
			String pDesc=request.getParameter("pDesc");
			int pPrice=Integer.parseInt(request.getParameter("pPrice"));
			int pDiscount=Integer.parseInt(request.getParameter("pDiscount"));
			int pQuantity=Integer.parseInt(request.getParameter("pQuantity"));
			int catId=Integer.parseInt(request.getParameter("catId"));
			Part part=request.getPart("pPic");
			
			
			Product p=new Product();
			p.setpName(pName);
			p.setpDesc(pDesc);
			p.setpPrice(pPrice);
			p.setpDiscount(pDiscount);
			p.setpQuantity(pQuantity);
			String fileName=safeFileName(part.getSubmittedFileName());
			p.setpPhoto(fileName);
			
			
			//get category by id
			
			CategoryDao cdao= new CategoryDao(FactoryProvider.getFactory());
			Category category=cdao.getCategoryById(catId);
			p.setCategory(category);
			
			
			//product save
			ProductDao pdao=new ProductDao(FactoryProvider.getFactory());
			pdao.saveProduct(p);
			
			//pic upload
			
			//find out the path to uploaad photo
			
			try (InputStream is = part.getInputStream()) {
				String path=request.getRealPath("img")+File.separator+"products"+File.separator+fileName;
				Files.copy(is, Paths.get(path), StandardCopyOption.REPLACE_EXISTING);
			} catch (Exception e) {
				e.printStackTrace();
			}
			
			HttpSession httpsession= request.getSession();
			httpsession.setAttribute("message","Product added successfully:");
			response.sendRedirect("admin.jsp");
			return;
			
			
			
			
			
			
		}

	}

	static boolean isAdmin(Object user) {
		return user instanceof User && "admin".equals(((User) user).getUserType());
	}

	static String safeFileName(String submitted) {
		String name = submitted == null ? "" : submitted.replace('\\', '/');
		name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[^A-Za-z0-9._-]", "_");
		return name.isEmpty() || name.startsWith(".") ? "upload" + name : name;
	}

}
