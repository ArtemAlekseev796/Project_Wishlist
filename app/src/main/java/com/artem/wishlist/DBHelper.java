package com.artem.wishlist;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DBHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "WishlistDB.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_ITEMS = "items";
    private static final String COL_ITEM_ID = "id";
    private static final String COL_ITEM_TITLE = "title";
    private static final String COL_ITEM_CATEGORY = "category";

    private static final String TABLE_CATEGORIES = "categories";
    private static final String COL_CAT_ID = "id";
    private static final String COL_CAT_NAME = "name";

    public DBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_ITEMS + " ("
                + COL_ITEM_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_ITEM_TITLE + " TEXT NOT NULL, "
                + COL_ITEM_CATEGORY + " TEXT NOT NULL)");

        db.execSQL("CREATE TABLE " + TABLE_CATEGORIES + " ("
                + COL_CAT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_CAT_NAME + " TEXT NOT NULL UNIQUE)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ITEMS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CATEGORIES);
        onCreate(db);
    }

    public void seedDefaultCategoriesIfEmpty(List<String> defaultCategories) {
        SQLiteDatabase db = this.getWritableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_CATEGORIES, null);
            if (cursor.moveToFirst() && cursor.getInt(0) == 0) {
                for (int i = 0; i < defaultCategories.size(); i++) {
                    addCategoryIfNotExists(defaultCategories.get(i));
                }
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    public boolean renameCategory(String oldName, String newName) {
        String cleanOld = oldName.trim();
        String cleanNew = newName.trim();
        if (cleanOld.isEmpty() || cleanNew.isEmpty()) {
            return false;
        }
        if (cleanOld.equalsIgnoreCase(cleanNew)) {
            return true;
        }

        SQLiteDatabase db = this.getWritableDatabase();
        if (categoryExists(db, cleanNew)) {
            return false;
        }

        ContentValues catValues = new ContentValues();
        catValues.put(COL_CAT_NAME, cleanNew);
        int updated = db.update(
                TABLE_CATEGORIES,
                catValues,
                COL_CAT_NAME + " = ?",
                new String[]{cleanOld}
        );

        if (updated > 0) {
            ContentValues itemValues = new ContentValues();
            itemValues.put(COL_ITEM_CATEGORY, cleanNew);
            db.update(
                    TABLE_ITEMS,
                    itemValues,
                    COL_ITEM_CATEGORY + " = ?",
                    new String[]{cleanOld}
            );
            return true;
        }
        return false;
    }

    public boolean deleteCategory(String categoryName) {
        String target = categoryName.trim();
        if (target.isEmpty()) {
            return false;
        }

        SQLiteDatabase db = this.getWritableDatabase();
        int deleted = db.delete(
                TABLE_CATEGORIES,
                COL_CAT_NAME + " = ?",
                new String[]{target}
        );
        return deleted > 0;
    }

    public void clearAllCategories() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_CATEGORIES, null, null);
    }

    public void addCategoryIfNotExists(String categoryName) {
        String cleanName = categoryName.trim();
        if (cleanName.isEmpty()) {
            return;
        }

        SQLiteDatabase db = this.getWritableDatabase();
        if (categoryExists(db, cleanName)) {
            return;
        }

        ContentValues values = new ContentValues();
        values.put(COL_CAT_NAME, cleanName);
        db.insert(TABLE_CATEGORIES, null, values);
    }

    public List<String> getAllCategories() {
        return getCategories(this.getReadableDatabase());
    }

    private List<String> getCategories(SQLiteDatabase db) {
        List<String> result = new ArrayList<>();
        Cursor cursor = null;
        try {
            cursor = db.query(
                    TABLE_CATEGORIES,
                    new String[]{COL_CAT_NAME},
                    null,
                    null,
                    null,
                    null,
                    COL_CAT_ID + " ASC"
            );
            int nameIdx = cursor.getColumnIndex(COL_CAT_NAME);
            if (nameIdx != -1) {
                while (cursor.moveToNext()) {
                    result.add(cursor.getString(nameIdx));
                }
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return result;
    }

    private boolean categoryExists(SQLiteDatabase db, String name) {
        List<String> cats = getCategories(db);
        for (int i = 0; i < cats.size(); i++) {
            if (cats.get(i).equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    public List<WishlistItem> getAllItems() {
        List<WishlistItem> result = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.query(
                    TABLE_ITEMS,
                    new String[]{COL_ITEM_ID, COL_ITEM_TITLE, COL_ITEM_CATEGORY},
                    null,
                    null,
                    null,
                    null,
                    COL_ITEM_ID + " DESC"
            );
            int idIdx = cursor.getColumnIndex(COL_ITEM_ID);
            int titleIdx = cursor.getColumnIndex(COL_ITEM_TITLE);
            int catIdx = cursor.getColumnIndex(COL_ITEM_CATEGORY);

            if (idIdx != -1 && titleIdx != -1 && catIdx != -1) {
                while (cursor.moveToNext()) {
                    long id = cursor.getLong(idIdx);
                    String title = cursor.getString(titleIdx);
                    String category = cursor.getString(catIdx);
                    result.add(new WishlistItem(id, title, category));
                }
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return result;
    }

    public long insertItem(String title, String category) {
        ContentValues values = new ContentValues();
        values.put(COL_ITEM_TITLE, title);
        values.put(COL_ITEM_CATEGORY, category);
        return this.getWritableDatabase().insert(TABLE_ITEMS, null, values);
    }

    public int updateItem(WishlistItem item) {
        ContentValues values = new ContentValues();
        values.put(COL_ITEM_TITLE, item.getTitle());
        values.put(COL_ITEM_CATEGORY, item.getCategory());
        return this.getWritableDatabase().update(
                TABLE_ITEMS,
                values,
                COL_ITEM_ID + " = ?",
                new String[]{String.valueOf(item.getId())}
        );
    }

    public int deleteItem(long id) {
        return this.getWritableDatabase().delete(
                TABLE_ITEMS,
                COL_ITEM_ID + " = ?",
                new String[]{String.valueOf(id)}
        );
    }
}