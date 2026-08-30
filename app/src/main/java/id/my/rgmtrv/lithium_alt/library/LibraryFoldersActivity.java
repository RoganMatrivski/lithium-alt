package id.my.rgmtrv.lithium_alt.library;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;
import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import id.my.rgmtrv.lithium_alt.BaseActivity;
import id.my.rgmtrv.lithium_alt.R;
import id.my.rgmtrv.lithium_alt.util.AppExecutors;
import java.util.List;

public class LibraryFoldersActivity extends BaseActivity {
    private RecyclerView mRecyclerView;
    private View mEmptyView;
    private Button mBtnAddFirst;
    private FloatingActionButton mFabAdd;
    private LibraryFoldersAdapter mAdapter;

    private final ActivityResultLauncher<Intent> mFolderPickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            new ActivityResultCallback<ActivityResult>() {
                @Override
                public void onActivityResult(ActivityResult result) {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        Uri treeUri = result.getData().getData();
                        if (treeUri != null) {
                            onFolderPicked(treeUri);
                        }
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setContentView(R.layout.activity_library_folders);
        setTitle(R.string.pref_library_folder_title);
        setDisplayUpButton(true);

        this.mRecyclerView = findViewById(R.id.recycler_view);
        this.mEmptyView = findViewById(R.id.empty_view);
        this.mBtnAddFirst = findViewById(R.id.btn_add_first_folder);
        this.mFabAdd = findViewById(R.id.fab_add_folder);

        this.mRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        this.mRecyclerView.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));

        this.mAdapter = new LibraryFoldersAdapter(new LibraryFoldersAdapter.OnFolderDeleteClickListener() {
            @Override
            public void onFolderDeleteClick(LibraryFolder folder) {
                confirmDeleteFolder(folder);
            }
        });
        this.mRecyclerView.setAdapter(this.mAdapter);

        View.OnClickListener addClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launchFolderPicker();
            }
        };

        this.mBtnAddFirst.setOnClickListener(addClickListener);
        this.mFabAdd.setOnClickListener(addClickListener);

        loadFolders();
    }

    private void loadFolders() {
        AppExecutors.getInstance().diskIO().execute(new Runnable() {
            @Override
            public void run() {
                final List<LibraryFolder> folders = LibraryFolderRepository.getFolders(LibraryFoldersActivity.this);
                AppExecutors.getInstance().mainThread().execute(new Runnable() {
                    @Override
                    public void run() {
                        updateUi(folders);
                    }
                });
            }
        });
    }

    private void updateUi(List<LibraryFolder> folders) {
        this.mAdapter.setFolders(folders);
        if (folders.isEmpty()) {
            this.mRecyclerView.setVisibility(View.GONE);
            this.mEmptyView.setVisibility(View.VISIBLE);
        } else {
            this.mRecyclerView.setVisibility(View.VISIBLE);
            this.mEmptyView.setVisibility(View.GONE);
        }
    }

    private void launchFolderPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
        try {
            this.mFolderPickerLauncher.launch(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Unable to open folder picker", Toast.LENGTH_SHORT).show();
        }
    }

    private void onFolderPicked(final Uri treeUri) {
        AppExecutors.getInstance().diskIO().execute(new Runnable() {
            @Override
            public void run() {
                LibraryFolderRepository.addFolder(LibraryFoldersActivity.this, treeUri);
                triggerLibraryUpdate();
                loadFolders();
            }
        });
    }

    private void confirmDeleteFolder(final LibraryFolder folder) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.pref_library_folder_title)
                .setMessage(getString(R.string.pref_library_folder_remove_confirm, folder.getDisplayName()))
                .setPositiveButton(R.string.action_books_delete, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        deleteFolder(folder);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void deleteFolder(final LibraryFolder folder) {
        AppExecutors.getInstance().diskIO().execute(new Runnable() {
            @Override
            public void run() {
                LibraryFolderRepository.removeFolder(LibraryFoldersActivity.this, folder);
                triggerLibraryUpdate();
                loadFolders();
            }
        });
    }

    private void triggerLibraryUpdate() {
        LibraryUpdate.run(getApplicationContext(), new LibraryUpdate.Listener() {
            @Override
            public void onLibraryUpdateAddedBook() {}

            @Override
            public void onLibraryUpdateDone(LibraryUpdate.Result result) {}

            @Override
            public void onLibraryUpdateFoundBook() {}
        }, true);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
