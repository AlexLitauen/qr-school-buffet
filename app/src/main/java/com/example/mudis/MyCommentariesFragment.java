package com.example.mudis;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.mudis.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

/**
 * A simple {@link Fragment} subclass that displays the current user's comments.
 * This fragment retrieves comments associated with the logged-in user from Firestore
 * and displays them in a RecyclerView. If the user has no comments, a message
 * indicating this is shown.
 */
public class MyCommentariesFragment extends Fragment {

    private RecyclerView recyclerView; // RecyclerView to display comments
    private TextView noCommentsText; // TextView to display message when no comments are found
    private ArrayList<Comment> commentList = new ArrayList<>(); // List to store comments
    private UserCommentAdapter adapter; // Adapter for RecyclerView
    private FirebaseFirestore db; // Firestore instance for database operations
    private FirebaseUser currentUser; // Current user authenticated with Firebase

    /**
     * Inflates the layout for this fragment and initializes the views.
     *
     * @param inflater The LayoutInflater object that can be used to inflate
     *                 any views in the fragment.
     * @param container The parent view that the fragment's UI should be attached to.
     * @param savedInstanceState If non-null, this fragment is being re-constructed
     *                          from a previous saved state.
     * @return The View for the fragment's UI, or null.
     */
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_my_commentaries, container, false);

        initViews(view);

        return view;
    }
    /**
     * Initializes the views and sets up the RecyclerView for displaying user commentaries.
     * This method finds the RecyclerView and TextView for displaying the "no comments" message,
     * initializes Firebase instances, creates and sets the adapter for the RecyclerView,
     * and sets the layout manager. Finally, it triggers the loading of comments.
     *
     * @param view The root view of the fragment.
     */
    private void initViews(View view) {
        recyclerView = view.findViewById(R.id.rv_commentaries);
        noCommentsText = view.findViewById(R.id.tv_no_commentaries);

        db = FirebaseFirestore.getInstance();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();

        adapter = new UserCommentAdapter(commentList, getContext());
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        loadComments();
    }

    /**
     * Loads comments from the Firestore database for the current user.
     * Retrieves comments where the "userId" field matches the current user's ID.
     * Updates the UI based on whether comments are found.
     */
    private void loadComments() {
        if (currentUser == null) return;

        String userId = currentUser.getUid();
        db.collection("comments")
                .whereEqualTo("userId", userId)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        commentList.clear();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            // Convert Firestore document to Comment object
                            Comment comment = document.toObject(Comment.class);
                            // Add the comment to the list
                            commentList.add(comment);
                            // Notify the adapter that the data has changed
                            adapter.notifyDataSetChanged();
                        }

                        // Update UI based on whether comments are found
                        if (commentList.isEmpty()) {
                            // Show "no comments" message
                            noCommentsText.setVisibility(View.VISIBLE);
                            recyclerView.setVisibility(View.GONE);
                        } else {
                            // Hide "no comments" message and show comments
                            noCommentsText.setVisibility(View.GONE);
                            recyclerView.setVisibility(View.VISIBLE);
                        }
                    } else {
                        // Handle failure to retrieve comments
                        noCommentsText.setVisibility(View.VISIBLE);
                        recyclerView.setVisibility(View.GONE);
                    }
                })
                .addOnFailureListener(e -> {
                    // Handle failure to retrieve comments
                    noCommentsText.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                });
    }
}
