package be.hvwebsites.homemeasurements.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import be.hvwebsites.homemeasurements.EntityManager;
import be.hvwebsites.homemeasurements.ManageEntities;
import be.hvwebsites.homemeasurements.R;
import be.hvwebsites.homemeasurements.adapters.NothingSelectedSpinnerAdapter;
import be.hvwebsites.homemeasurements.adapters.TextItemListAdapter;
import be.hvwebsites.homemeasurements.constants.SpecificData;
import be.hvwebsites.homemeasurements.entities.Location;
import be.hvwebsites.homemeasurements.helpers.IDNumber;
import be.hvwebsites.homemeasurements.helpers.ListItemHelper;
import be.hvwebsites.homemeasurements.statics.StaticData;
import be.hvwebsites.homemeasurements.viewmodels.EntitiesViewModel;

public class ListEntitiesFragment extends Fragment {
    private EntitiesViewModel viewModel;
    private List<ListItemHelper> itemList = new ArrayList<>();
    private String entityType;
    private String locationstr;

    // Toegevoegd vanuit android tutorial
    public ListEntitiesFragment(){
        super(R.layout.fragment_list_entities);
    }

    private FragmentManager getSupportFragmentManager() {
        return null;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_list_entities, container, false);
    }

    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Via het viewmodel uit de activity kan je over de data beschikken !
        viewModel = new ViewModelProvider(requireActivity()).get(EntitiesViewModel.class);

        // Wat zijn de argumenten die werden meegegeven entityType ?
        entityType = requireArguments().getString(SpecificData.ENTITY_TYPE);

        // Recyclerview definieren
        RecyclerView recyclerView = view.findViewById(R.id.recycler_list_entities);
        final TextItemListAdapter adapter = new TextItemListAdapter(this.getContext());
        recyclerView.setAdapter(adapter);
        recyclerView.setLayoutManager(new LinearLayoutManager(this.getContext()));
        itemList.clear();

        // Vullen recyclerview vlgns entity type
        switch (entityType){
            case SpecificData.ENTITY_TYPE_1:
                // Vullen met locations
                if (!viewModel.locationsEmpty()){
                    itemList.addAll(viewModel.getLocationItemList());
                }
                break;
            case SpecificData.ENTITY_TYPE_2:
                // Als het over meters gaat, dan moet de location meegegeven zijn
                locationstr = requireArguments().getString(SpecificData.ENTITY_TYPE_1);

                // Vullen met meters die bij de location horen
                if (viewModel.getMeterList().size() > 0){
                    itemList.addAll(viewModel.getMeterItemList(viewModel.getLocationByName(locationstr)));
                }
                break;
            default:
                break;
        }
        adapter.setItemList(itemList);

        // om te kunnen swipen in de recyclerview ; swippen == deleten
        ItemTouchHelper helper = new ItemTouchHelper(
                new ItemTouchHelper.SimpleCallback(0,
                        ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
                    @Override
                    public boolean onMove(@NonNull RecyclerView recyclerView,
                                          @NonNull RecyclerView.ViewHolder viewHolder,
                                          @NonNull RecyclerView.ViewHolder target) {
                        return false;
                    }
                    @Override
                    public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                        Toast.makeText(ListEntitiesFragment.super.getContext(),
                                "Deleting item ... ",
                                Toast.LENGTH_LONG).show();
                        // Bepalen entity IDNumber to be deleted
                        int position = viewHolder.getAdapterPosition();
                        IDNumber idNumberToBeDeleted = itemList.get(position).getItemID();
                        // Leegmaken itemlist
                        itemList.clear();
                        // Delete vlgns entity type
                        switch (entityType){
                            case SpecificData.ENTITY_TYPE_1:
                                viewModel.deleteLocationByID(idNumberToBeDeleted);
                                itemList.addAll(viewModel.getLocationItemList());
                                break;
                            case SpecificData.ENTITY_TYPE_2:
                                // delete ve meter
                                viewModel.deleteMeterByID(idNumberToBeDeleted);
                                // ophalen een lijst mt metrnamen
                                itemList.addAll(viewModel.getMeterItemList(
                                        viewModel.getLocationByName(locationstr)
                                ));
                                break;
                        }
                        // Refresh recyclerview
                        adapter.setEntityType(entityType);
                        adapter.setItemList(itemList);
                    }
                });
        helper.attachToRecyclerView(recyclerView);
        adapter.setEntityType(entityType);
        adapter.setItemList(itemList);
    }
}
