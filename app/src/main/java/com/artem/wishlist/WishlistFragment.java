package com.artem.wishlist;

import android.app.AlertDialog;
import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class WishlistFragment extends Fragment {

    private static final String ALL_CATEGORIES = "Усі";

    private static final List<String> DEFAULT_CATEGORIES = Arrays.asList(
            "Фільми",
            "Ігри",
            "Книги",
            "Серіали",
            "Мультсеріали",
            "Мультфільми",
            "Комікси"
    );

    private DBHelper dbHelper;

    private ImageButton btnSearch;
    private EditText etSearch;
    private Spinner spCategoryFilter;
    private Button btnEditCategory;
    private Button btnAdd;
    private ListView lvWishlist;

    private final List<WishlistItem> allItems = new ArrayList<>();
    private final List<WishlistItem> displayedItems = new ArrayList<>();
    private ArrayAdapter<WishlistItem> listAdapter;

    private final List<String> categories = new ArrayList<>();
    private final List<String> filterOptions = new ArrayList<>();
    private ArrayAdapter<String> spinnerAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_wishlist, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        dbHelper = new DBHelper(requireContext());
        dbHelper.seedDefaultCategoriesIfEmpty(DEFAULT_CATEGORIES);

        btnSearch = view.findViewById(R.id.btnSearch);
        etSearch = view.findViewById(R.id.etSearch);
        spCategoryFilter = view.findViewById(R.id.spCategoryFilter);
        btnEditCategory = view.findViewById(R.id.btnEditCategory);
        btnAdd = view.findViewById(R.id.btnAdd);
        lvWishlist = view.findViewById(R.id.lvWishlist);

        reloadDataFromDb();

        spinnerAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                filterOptions
        );
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategoryFilter.setAdapter(spinnerAdapter);

        listAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_list_item_1,
                displayedItems
        );
        lvWishlist.setAdapter(listAdapter);

        btnSearch.setOnClickListener(v -> toggleSearchBar());
        btnEditCategory.setOnClickListener(v -> showCategoryManageDialog());
        btnAdd.setOnClickListener(v -> showItemDialog(null));

        lvWishlist.setOnItemClickListener((parent, itemView, position, id) -> {
            showItemDialog(displayedItems.get(position));
        });

        lvWishlist.setOnItemLongClickListener((parent, itemView, position, id) -> {
            showDeleteDialog(displayedItems.get(position));
            return true;
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                refreshList();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        spCategoryFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View selectedView, int position, long id) {
                refreshList();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        refreshList();
    }

    private void toggleSearchBar() {
        InputMethodManager imm = (InputMethodManager) requireContext()
                .getSystemService(Context.INPUT_METHOD_SERVICE);

        if (etSearch.getVisibility() == View.VISIBLE) {
            etSearch.setText("");
            etSearch.setVisibility(View.GONE);
            etSearch.clearFocus();
            if (imm != null) {
                imm.hideSoftInputFromWindow(etSearch.getWindowToken(), 0);
            }
        } else {
            etSearch.setVisibility(View.VISIBLE);
            etSearch.requestFocus();
            if (imm != null) {
                imm.showSoftInput(etSearch, InputMethodManager.SHOW_IMPLICIT);
            }
        }
    }

    private void reloadDataFromDb() {
        categories.clear();
        categories.addAll(dbHelper.getAllCategories());

        allItems.clear();
        allItems.addAll(dbHelper.getAllItems());

        filterOptions.clear();
        filterOptions.add(ALL_CATEGORIES);
        filterOptions.addAll(categories);
    }

    private void refreshAllViews(String selectCategoryAfter) {
        reloadDataFromDb();
        spinnerAdapter.notifyDataSetChanged();
        if (selectCategoryAfter != null) {
            int idx = filterOptions.indexOf(selectCategoryAfter);
            if (idx >= 0) {
                spCategoryFilter.setSelection(idx);
            }
        }
        refreshList();
    }

    private void showCategoryManageDialog() {
        if (categories.isEmpty()) {
            Toast.makeText(requireContext(), "Категорій немає", Toast.LENGTH_SHORT).show();
            return;
        }

        int initialIndex = 0;
        String currentFilter = (String) spCategoryFilter.getSelectedItem();
        if (currentFilter != null && !ALL_CATEGORIES.equals(currentFilter)) {
            int found = categories.indexOf(currentFilter);
            if (found >= 0) {
                initialIndex = found;
            }
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Керування категорією");

        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(40, 20, 40, 10);

        final Spinner spTargetCategory = new Spinner(requireContext());
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                categories
        );
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTargetCategory.setAdapter(catAdapter);
        spTargetCategory.setSelection(initialIndex);
        container.addView(spTargetCategory);

        final EditText etRenameInput = new EditText(requireContext());
        etRenameInput.setHint("Нова назва категорії");
        etRenameInput.setText(categories.get(initialIndex));
        container.addView(etRenameInput);

        spTargetCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                etRenameInput.setText(categories.get(position));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        builder.setView(container);

        builder.setPositiveButton("Перейменувати", (dialog, which) -> {
            String oldName = (String) spTargetCategory.getSelectedItem();
            String newName = etRenameInput.getText().toString().trim();

            if (newName.isEmpty()) {
                Toast.makeText(requireContext(), "Введи нову назву", Toast.LENGTH_SHORT).show();
                return;
            }

            if (dbHelper.renameCategory(oldName, newName)) {
                refreshAllViews(newName);
                Toast.makeText(requireContext(), "Категорію оновлено", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(requireContext(), "Не вдалося перейменувати", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNeutralButton("Видалити", (dialog, which) -> {
            String selectedCat = (String) spTargetCategory.getSelectedItem();
            confirmDeleteCategory(selectedCat);
        });

        builder.setNegativeButton("Скасувати", null);
        builder.show();
    }

    private void confirmDeleteCategory(String categoryName) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Видалити категорію?")
                .setMessage("Видалити категорію \"" + categoryName + "\"?")
                .setPositiveButton("Видалити", (dialog, which) -> {
                    if (dbHelper.deleteCategory(categoryName)) {
                        refreshAllViews(ALL_CATEGORIES);
                        Toast.makeText(requireContext(), "Категорію видалено", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Скасувати", null)
                .show();
    }

    private void showItemDialog(final WishlistItem existingItem) {
        final boolean isEditing = (existingItem != null);

        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle(isEditing ? "Редагувати запис" : "Новий запис");

        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(40, 20, 40, 10);

        final EditText etTitleInput = new EditText(requireContext());
        etTitleInput.setHint("Назва (фільм, гра, книга...)");
        if (isEditing) {
            etTitleInput.setText(existingItem.getTitle());
        }
        container.addView(etTitleInput);

        final Spinner spChooseCategory = new Spinner(requireContext());
        if (!categories.isEmpty()) {
            ArrayAdapter<String> chooseAdapter = new ArrayAdapter<>(
                    requireContext(),
                    android.R.layout.simple_spinner_item,
                    categories
            );
            chooseAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spChooseCategory.setAdapter(chooseAdapter);

            if (isEditing) {
                int catIndex = categories.indexOf(existingItem.getCategory());
                if (catIndex >= 0) {
                    spChooseCategory.setSelection(catIndex);
                }
            }
            container.addView(spChooseCategory);
        }

        final EditText etNewCategory = new EditText(requireContext());
        etNewCategory.setHint("Або впиши нову категорію");
        container.addView(etNewCategory);

        builder.setView(container);
        builder.setPositiveButton("Зберегти", null);
        builder.setNegativeButton("Скасувати", null);

        AlertDialog dialog = builder.create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = etTitleInput.getText().toString().trim();
            String customCat = etNewCategory.getText().toString().trim();

            if (title.isEmpty()) {
                Toast.makeText(requireContext(), "Введи назву", Toast.LENGTH_SHORT).show();
                return;
            }

            String finalCategory;
            if (!customCat.isEmpty()) {
                dbHelper.addCategoryIfNotExists(customCat);
                finalCategory = customCat;
            } else if (spChooseCategory.getSelectedItem() != null) {
                finalCategory = (String) spChooseCategory.getSelectedItem();
            } else {
                finalCategory = "Без категорії";
            }

            if (isEditing) {
                existingItem.setTitle(title);
                existingItem.setCategory(finalCategory);
                dbHelper.updateItem(existingItem);
                refreshAllViews(null);
            } else {
                long newId = dbHelper.insertItem(title, finalCategory);
                if (newId != -1) {
                    refreshAllViews(null);
                } else {
                    Toast.makeText(requireContext(), "Помилка збереження", Toast.LENGTH_SHORT).show();
                }
            }

            dialog.dismiss();
        });
    }

    private void showDeleteDialog(final WishlistItem itemToDelete) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Видалити запис?")
                .setMessage("Видалити \"" + itemToDelete.getTitle() + "\" зі списку?")
                .setPositiveButton("Видалити", (dialog, which) -> {
                    dbHelper.deleteItem(itemToDelete.getId());
                    allItems.remove(itemToDelete);
                    refreshList();
                })
                .setNegativeButton("Скасувати", null)
                .show();
    }

    private void refreshList() {
        String query = etSearch.getText().toString().trim().toLowerCase();
        String selectedCategory = (String) spCategoryFilter.getSelectedItem();
        if (selectedCategory == null) {
            selectedCategory = ALL_CATEGORIES;
        }

        displayedItems.clear();
        for (WishlistItem item : allItems) {
            boolean matchesCategory = ALL_CATEGORIES.equals(selectedCategory)
                    || selectedCategory.equalsIgnoreCase(item.getCategory());
            boolean matchesQuery = query.isEmpty()
                    || item.getTitle().toLowerCase().contains(query);

            if (matchesCategory && matchesQuery) {
                displayedItems.add(item);
            }
        }
        listAdapter.notifyDataSetChanged();
    }
}