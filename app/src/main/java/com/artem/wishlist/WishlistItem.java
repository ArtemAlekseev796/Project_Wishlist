package com.artem.wishlist;

public class WishlistItem {
    private long id;
    private String title;
    private String category;

    public WishlistItem(long id, String title, String category) {
        this.id = id;
        this.title = title;
        this.category = category;
    }

    public WishlistItem(String title, String category) {
        this(-1, title, category);
    }

    public long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    @Override
    public String toString() {
        return title + " [" + category + "]";
    }
}