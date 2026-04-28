package com.library.utils;

import com.library.models.Book;
import com.library.models.CartItem;
import java.util.ArrayList;
import java.util.List;

public class CartManager {
    private static CartManager instance;
    private List<CartItem> items;

    private CartManager() {
        items = new ArrayList<>();
    }

    public static CartManager getInstance() {
        if (instance == null) instance = new CartManager();
        return instance;
    }

    public void addBook(Book book) {
        for (CartItem item : items) {
            if (item.getBook().getBookId() == book.getBookId()) {
                item.incrementQuantity();
                return;
            }
        }
        items.add(new CartItem(book));
    }

    public void removeBook(int bookId) {
        items.removeIf(item -> item.getBook().getBookId() == bookId);
    }

    public void updateQuantity(int bookId, int quantity) {
        for (CartItem item : items) {
            if (item.getBook().getBookId() == bookId) {
                if (quantity <= 0) removeBook(bookId);
                else item.setQuantity(quantity);
                return;
            }
        }
    }

    public List<CartItem> getItems() { return new ArrayList<>(items); }
    public void clearCart() { items.clear(); }
    public int getItemCount() { return items.size(); }
}