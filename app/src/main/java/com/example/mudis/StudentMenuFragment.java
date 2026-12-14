package com.example.mudis;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;

public class StudentMenuFragment extends Fragment{

    private RecyclerView rvMenuItems;
    private StudentMenuAdapter studentMenuAdapter;
    private ArrayList<Dish> menuItems;

    public StudentMenuFragment() {
        // Required empty public constructor
    }



    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_student_menu, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initViews(view);
    }

    private void initViews(View view){
        // Initialize UI elements
        rvMenuItems = view.findViewById(R.id.rvMenuItems);

        // Setup RecyclerView
        menuItems = new ArrayList<>();
        studentMenuAdapter = new StudentMenuAdapter(this, menuItems, getContext());
        rvMenuItems.setLayoutManager(new LinearLayoutManager(getContext()));
        rvMenuItems.setAdapter(studentMenuAdapter);

        initializeData();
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
                                studentMenuAdapter.notifyDataSetChanged();
                            }
                        }
                    }
                    studentMenuAdapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {

                });
    }
}