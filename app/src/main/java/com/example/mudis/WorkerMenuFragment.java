package com.example.mudis;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;

public class WorkerMenuFragment extends Fragment implements View.OnClickListener {

    private RecyclerView rvMenuItems;
    private FloatingActionButton fabAddItem;
    private WorkerMenuAdapter workerMenuAdapter;
    private ArrayList<Dish> menuItems;

    public WorkerMenuFragment(){

    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        // Inflate the fragment's layout
        return inflater.inflate(R.layout.fragment_worker_menu, container, false);
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initViews(view);
    }

    private void initViews(View view){
        // Initialize UI elements
        rvMenuItems = view.findViewById(R.id.rvMenuItems);
        fabAddItem = view.findViewById(R.id.fabAddItem);

        // Setup RecyclerView
        menuItems = new ArrayList<>();
        workerMenuAdapter = new WorkerMenuAdapter(this, menuItems, getContext());
        rvMenuItems.setLayoutManager(new LinearLayoutManager(getContext()));
        rvMenuItems.setAdapter(workerMenuAdapter);

        initializeData();

        // Set FAB click listener
        fabAddItem.setOnClickListener(this);
    }


    /**
     * Fetches dish data from Firestore and populates the menu.
     *
     * <p>Connects to Firestore, retrieves all documents from the "dishes" collection,
     * converts them to `Dish` objects, and updates the `menuItems` list and `workerMenuAdapter`.
     * </p>
     */
    public void initializeData() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("dishes")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    menuItems.clear(); // clear old items first
                    if (!queryDocumentSnapshots.isEmpty()) {
                        for (DocumentSnapshot document : queryDocumentSnapshots.getDocuments()) {
                            Dish dish = document.toObject(Dish.class);
                            if (dish != null) {
                                //dish.setDishId(document.getId());
                                menuItems.add(dish);
                                workerMenuAdapter.notifyDataSetChanged();
                            }
                        }
                    }
                    workerMenuAdapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {

                });
    }

    /**
     * Handles click events on the view.
     *
     * <p>This method is called when a view has been clicked. It checks which view was clicked
     * and performs the corresponding action.
     *
     * <p>If the clicked view is {@code fabAddItem} (Floating Action Button for adding items):
     * <ul>
     *     <li>A new instance of {@link AddDishDialog} is created.</li>
     *     <li>An {@code OnDishChangedListener} is set on the dialog. When the dish is changed
     *         (e.g., a new dish is added or an existing one is modified), the
     *         {@link #initializeData()} method is called to refresh the displayed data.</li>
     *     <li>The dialog is shown using the {@code getSupportFragmentManager()} and a tag "AddDishDialog".</li>
     * </ul>
     *
     * @param v The view that was clicked.
     */
    @Override
    public void onClick(View v) {
        if(v == fabAddItem) {
            // Add menu item
            AddDishDialog dialog = new AddDishDialog();
            //dialog.setOnDishChangedListener(this::initializeData);
            dialog.setParentFragment(this); // Custom method to set the parent
            dialog.show(this.getChildFragmentManager(), "AddDishDialog");
        }
    }

    /*
     * This method is called whenever an item in your options menu is selected.
     * The default implementation simply returns false to have the normal processing happen
     * (calling the item's Runnable or sending a message to its Handler as appropriate).
     * You can use this method for anyMenuItemHandling.
     *
     * @param item The menu item that was selected.
     * @return boolean Return false to allow normal menu processing to
     *         proceed, true to consume it here.
     */
    /*@Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            Intent menuIntent = new Intent(MenuActivity.this, MainActivity.class);
            startActivity(menuIntent);
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }*/

    /*
     * Called when the activity will start interacting with the user.
     * At this point your activity is at the top of the activity stack,
     * with user input going to it.
     *
     * This method is called after {@link #onRestart()} and {@link #onStart()},
     * or when the activity is being resumed from a paused state.
     *
     * In this implementation, it calls the superclass's onResume method and
     * then calls {@link #initializeData()} to refresh or re-initialize
     * the activity's data. This is often done here to ensure data is
     * up-to-date when the activity becomes visible again.
     */
    /*@Override
    protected void onResume() {
        super.onResume();
        initializeData();
    }*/
}