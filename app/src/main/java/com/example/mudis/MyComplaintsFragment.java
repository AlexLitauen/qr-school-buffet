package com.example.mudis;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

/**
 * A simple {@link Fragment} subclass that displays a list of complaints submitted by the current user.
 * It fetches the user's complaints from Firestore and displays them in a RecyclerView.
 */
public class MyComplaintsFragment extends Fragment {

    private RecyclerView recyclerView; // recycler view to display complaints
    private TextView noComplaintsText; // text to display if no complaints are found
    private MyComplaintsAdapter adapter; // adapter to bind complaints to the recycler view
    private List<Complaint> complaintList; // list of complaints to display

    /**
     * Called to inflate the fragment's user interface.
     * Initializes the RecyclerView and fetches user complaints from Firestore.
     *
     * @param inflater The LayoutInflater object that can be used to inflate any views in the fragment.
     * @param container The parent view that the fragment's UI should be attached to.
     * @param savedInstanceState If non-null, this fragment is being re-constructed from a previous saved state.
     * @return The View for the fragment's UI, or null.
     */
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_my_complaints, container, false);

        initViews(view);

        return view;
    }

    /**
     * Initializes the views for the fragment. This includes finding and setting up the RecyclerView and the TextView for displaying messages when there are no complaints.
     * It also initializes the complaint list and sets up the adapter for the RecyclerView.
     *
     * @param view The root view of the fragment, typically the view returned by {@link #onCreateView}.
     */
    private void initViews(View view) {
        recyclerView = view.findViewById(R.id.rv_complaints);
        noComplaintsText = view.findViewById(R.id.tv_no_complaints);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        complaintList = new ArrayList<>();
        adapter = new MyComplaintsAdapter(complaintList, getContext());
        recyclerView.setAdapter(adapter);

        loadUserComplaints();
    }

    /**
     * Loads the current user's complaints from Firestore and displays them in the RecyclerView.
     * If no user is logged in, a message prompting login is displayed.
     * If there are no complaints for the logged-in user, a "no complaints" message is displayed.
     * Otherwise, the complaints are fetched, added to the {@link #complaintList}, and the
     * {@link #adapter} is notified of the data change.
     */
    private void loadUserComplaints() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser == null) {
            noComplaintsText.setVisibility(View.VISIBLE);
            noComplaintsText.setText("Log in to view complaint replies!");
            recyclerView.setVisibility(View.GONE);
            return;
        }

        String userId = currentUser.getUid();
        db.collection("complaints")
                .whereEqualTo("userID", userId)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        Log.d("FirestoreDebug", "Successfully fetched complaints");
                        complaintList.clear();
                        // Add all complaints to the list
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Log.d("FirestoreDebug", "Document: " + document.getData());
                            Complaint complaint = document.toObject(Complaint.class);
                            complaintList.add(complaint);
                            adapter.notifyDataSetChanged();
                        }

                        // If there are no complaints, display a message
                        if (complaintList.isEmpty()) {
                            noComplaintsText.setVisibility(View.VISIBLE);
                            recyclerView.setVisibility(View.GONE);
                        } else {
                            // Otherwise, display the complaints
                            noComplaintsText.setVisibility(View.GONE);
                            recyclerView.setVisibility(View.VISIBLE);
                            adapter.notifyDataSetChanged();
                        }
                    } else {
                        // Handle errors
                        Log.e("FirestoreDebug", "Error fetching complaints: " + task.getException());
                        noComplaintsText.setVisibility(View.VISIBLE);
                        recyclerView.setVisibility(View.GONE);
                    }
                })
                .addOnFailureListener(e -> {
                    // Handle errors
                    Log.e("FirestoreDebug", "Failure fetching complaints: " + e.getMessage());
                    noComplaintsText.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                });
    }
}
