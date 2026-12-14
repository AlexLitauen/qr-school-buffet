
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

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Locale;

public class ComplaintsFragment extends Fragment {

    private RecyclerView recyclerView;
    private ComplaintsAdapter adapter;
    private ArrayList<Complaint> complaintList = new ArrayList<>();
    private TextView tvComplaintCount;
    private FirebaseFirestore db;

    public ComplaintsFragment(){

    }


    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        // Inflate the fragment's layout
        return inflater.inflate(R.layout.fragment_complaints, container, false);
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initViews(view);
    }

    private void initViews(View view) {
        recyclerView = view.findViewById(R.id.rvComplaints);
        tvComplaintCount = view.findViewById(R.id.tvComplaintCount);
        getUnansweredComplaintCount().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                int count = task.getResult();
                tvComplaintCount.setText(String.format(Locale.getDefault(), "You have %d unanswered complaint(s)!", count));
            } else {
                // Handle the error, e.g., display a default message or log the error
                tvComplaintCount.setText("Could not load complaint count.");
                Log.e("ComplaintsFragment", "Error getting unanswered complaint count", task.getException());
            }
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ComplaintsAdapter(complaintList, getContext());
        recyclerView.setAdapter(adapter);
        db = FirebaseFirestore.getInstance();
        loadComplaints();
    }
    /*
     * This hook is called whenever an item in your options menu is selected.
     * The default implementation simply returns false to let the
     * normal processing happen (calling the item's Runnable or sending
     * a message to its Handler as appropriate).  You can use this method for
     * any items for which you would like to do processing without those
     * other facilities.
     *
     * <p>Derived classes should call through to the base class for it to
     * perform the default menu handling.
     *
     * @param item The menu item that was selected.
     * @return boolean Return false to allow normal menu processing to
     *         proceed, true to consume it here.
     *
     * @see #onCreateOptionsMenu
     */
    /*@Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            Intent menuIntent = new Intent(ComplaintsActivity.this, MainActivity.class);
            startActivity(menuIntent);
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }*/
    private void loadComplaints() {
        db.collection("complaints")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    complaintList.clear();
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        Complaint complaint = doc.toObject(Complaint.class);
                        if (complaint != null) {
                            complaint.setComplaintId(doc.getId());
                            complaintList.add(complaint);
                        }
                    }
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> Log.e("Complaints", "Error loading", e));
    }

    private Task<Integer> getUnansweredComplaintCount() {
        return FirebaseFirestore.getInstance()
                .collection("complaints")
                .get()
                .continueWith(task -> {
                    if (!task.isSuccessful()) {
                        Log.e("Complaints", "Error getting unanswered count", task.getException());
                        return -1; // Indicate an error
                    }
                    int unanswered = 0;
                    if (task.getResult() != null) {
                        for (DocumentSnapshot doc : task.getResult()) {
                            String answer = doc.getString("answer");
                            if (answer == null || answer.equals("No answer yet...")) {
                                unanswered++;
                            }
                        }
                    }
                    return unanswered;
                });
    }
}
