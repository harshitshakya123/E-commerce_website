package com.learn.mycart.dao;

import java.util.List;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.query.Query;

import com.learn.mycart.entities.Product;

public class ProductDao {
	
	private SessionFactory factory;

	public ProductDao(SessionFactory factory) {
		this.factory = factory;
	}
		
	
	
	public boolean saveProduct(Product product)
	{
		boolean f=false;
		
		try {
			
			Session session= this.factory.openSession();
			Transaction tx=session.beginTransaction();
			
			session.save(product);
			f=true;
			
			
			tx.commit();
			session.close();
			
		} catch (Exception e) {
			e.printStackTrace();
			f=false;
		}
		return f;
	}
	
	
	//get all products
	
	
	public List<Product> getAllProducts()
	{
		try (Session s = this.factory.openSession()) {
			Query<Product> query = s.createQuery("from Product", Product.class);
			return query.list();
		}
	}

	//get all products of given category
	public List<Product> getAllProductsById(int cid)
	{
		try (Session s = this.factory.openSession()) {
			Query<Product> query = s.createQuery("from Product as p where p.category.categoryId=:id", Product.class);
			query.setParameter("id", cid);
			return query.list();
		}
	}

}
