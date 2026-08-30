package id.my.rgmtrv.lithium_alt.prefs;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.preference.PreferenceFragmentCompat;
import androidx.recyclerview.widget.RecyclerView;
import id.my.rgmtrv.lithium_alt.util.Utils;

public abstract class BasePreferenceFragment extends PreferenceFragmentCompat {
    @Override // androidx.preference.PreferenceFragmentCompat, androidx.fragment.app.Fragment
    public View onCreateView(LayoutInflater layoutInflater, ViewGroup viewGroup, Bundle bundle) {
        View viewOnCreateView = super.onCreateView(layoutInflater, viewGroup, bundle);
        setDivider(null);
        return viewOnCreateView;
    }

    @Override // androidx.preference.PreferenceFragmentCompat
    public RecyclerView onCreateRecyclerView(LayoutInflater layoutInflater, ViewGroup viewGroup, Bundle bundle) {
        RecyclerView recyclerViewOnCreateRecyclerView = super.onCreateRecyclerView(layoutInflater, viewGroup, bundle);
        int iDpToPx = Utils.dpToPx(layoutInflater.getContext(), 8);
        recyclerViewOnCreateRecyclerView.setPadding(0, iDpToPx, 0, iDpToPx);
        return recyclerViewOnCreateRecyclerView;
    }
}
