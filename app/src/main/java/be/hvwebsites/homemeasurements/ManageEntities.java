package be.hvwebsites.homemeasurements;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

import be.hvwebsites.homemeasurements.adapters.NothingSelectedSpinnerAdapter;
import be.hvwebsites.homemeasurements.adapters.TextItemListAdapter;
import be.hvwebsites.homemeasurements.constants.SpecificData;
import be.hvwebsites.homemeasurements.helpers.IDNumber;
import be.hvwebsites.homemeasurements.helpers.ListItemHelper;
import be.hvwebsites.homemeasurements.repositories.CookieRepository;
import be.hvwebsites.homemeasurements.returninfo.ReturnInfo;
import be.hvwebsites.homemeasurements.statics.StaticData;
import be.hvwebsites.homemeasurements.viewmodels.EntitiesViewModel;

public class ManageEntities extends AppCompatActivity {
    // Activiteit om meerdere entities te beheren (toevoegen, aanpassen, deleten)
    // Device
    private final String deviceModel = Build.MODEL;
    private EntitiesViewModel viewModel;
    private List<ListItemHelper> itemList = new ArrayList<>();
    private String entityType = "";
    private String locationSelection = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_entities);

        // Recyclerview definieren
        RecyclerView recyclerView = findViewById(R.id.recycler_list_entities);
        TextItemListAdapter listEntitiesAdapter = new TextItemListAdapter(this);
        recyclerView.setAdapter(listEntitiesAdapter);
        LinearLayoutManager linearLayoutManager = new LinearLayoutManager(this);
        recyclerView.setLayoutManager(linearLayoutManager);

        // Spinner deactiveren, wordt terug geactiveerd voor meter
        Spinner locationForMeterSpinner = (Spinner) findViewById(R.id.spinnerForMeter);
        locationForMeterSpinner.setVisibility(View.INVISIBLE);

        // Data ophalen
        // Get a viewmodel from the viewmodelproviders
        viewModel = new ViewModelProvider(this).get(EntitiesViewModel.class);

        // Basis directory definitie
        String baseDir = getBaseContext().getFilesDir().getAbsolutePath();

        // Cookies definitie
        CookieRepository cookieRepository = new CookieRepository(baseDir);

        // Over welke entity gaat het --> intent nakijken
        Intent mgmtIntent = getIntent();
        entityType = mgmtIntent.getStringExtra(SpecificData.ENTITY_TYPE);
        if (entityType == null){
            //entityType = SpecificData.ENTITY_TYPE_1; //Default entity type indien de back arrows gebruikt worden
            // Beter is van cookie op te halen
            entityType = cookieRepository.getCookieValueFromLabel(SpecificData.ENTITY_TYPE);
        }

        // Initialize viewmodel mt data vh entitytype
        ReturnInfo viewModelStatus = new ReturnInfo(0);
        if (entityType.equals(SpecificData.ENTITY_TYPE_1)){
            viewModelStatus = viewModel.initLocations(baseDir);
        } else if (entityType.equals(SpecificData.ENTITY_TYPE_2)){
            viewModelStatus = viewModel.initMeters(baseDir);
        }
        if (viewModelStatus.getReturnCode() < 0) {
            Toast.makeText(ManageEntities.this, "Ophalen data is mislukt",
                    Toast.LENGTH_LONG).show();
        }
        if (viewModelStatus.getReturnMessage().length() > 0){
            Toast.makeText(ManageEntities.this, viewModelStatus.getReturnMessage()
                    ,Toast.LENGTH_LONG).show();
        }

        // Entity specifics
        TextView labelColHead1 = findViewById(R.id.listHeader);
        switch (entityType){
            case SpecificData.ENTITY_TYPE_1:
                setTitle(SpecificData.TITLE_LIST_ACTIVITY_T1);
                labelColHead1.setText(SpecificData.HEAD_LIST_ACTIVITY_T1);
                break;
            case SpecificData.ENTITY_TYPE_2:
                setTitle(SpecificData.TITLE_LIST_ACTIVITY_T2);
                // Column head invullen
                labelColHead1.setText(SpecificData.HEAD_LIST_ACTIVITY_T2);
                // Als het over meters gaat, dan moet eerst de location gekozen worden
                // in de spinner indien ze niet is meegegeven in de intent
                // Spinner activeren
                locationForMeterSpinner.setVisibility(View.VISIBLE);
                ArrayAdapter<String> locSpinAdapter = new ArrayAdapter(this,
                        android.R.layout.simple_spinner_item);
                locSpinAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                // Spinner vullen met locations
                List<String> locationNameList = viewModel.getLocationNameList();
                if (locationNameList.size() == 0){
                    locationForMeterSpinner.setAdapter(new NothingSelectedSpinnerAdapter(
                            locSpinAdapter, R.layout.contact_spinner_nothing_selected, this));
                }else {
                    locationForMeterSpinner.setAdapter(locSpinAdapter);
                }
                locSpinAdapter.addAll(viewModel.getLocationNameList());
                // is location meegegeven via intent ?
                if (mgmtIntent.hasExtra(SpecificData.LOCATION_SPIN)){
                    locationSelection = mgmtIntent.getStringExtra(SpecificData.LOCATION_SPIN);
                    locationForMeterSpinner
                            .setSelection(viewModel.getLocationIndexByName(locationSelection));
                }else {
                    // is er een cookie vr location
                    locationSelection = cookieRepository.getCookieValueFromLabel(SpecificData.LOC_MET_SPIN);
                    locationForMeterSpinner
                            .setSelection(viewModel.getLocationIndexByName(locationSelection));
                }
                // selection listener activeren
                locationForMeterSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                        locationSelection = String.valueOf(parent.getItemAtPosition(position));
                        viewModel.setSpinnerSelection(locationSelection);
                        if (viewModel.getLocationByName(locationSelection) != null){
                            // Haal meters op die bij een locatie horen
                            itemList.clear();
                            itemList.addAll(viewModel.getMeterItemList(
                                    viewModel.getLocationByName(locationSelection)));
                            listEntitiesAdapter.setEntityType(entityType);
                            listEntitiesAdapter.setItemList(itemList);

                        }
                    }
                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                });
                break;
        }

        // FloatingActionButton
        FloatingActionButton fab = findViewById(R.id.fab_manage_entities);
        fab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                addNewItem();
/*
                Intent manIntent = new Intent(ManageEntities.this, EditEntity.class);
                manIntent.putExtra(SpecificData.ENTITY_TYPE, entityType);
                manIntent.putExtra(StaticData.EXTRA_INTENT_KEY_ACTION, StaticData.ACTION_NEW);
                manIntent.putExtra(SpecificData.LOCATION_SPIN, locationSelection);
                startActivity(manIntent);
*/
            }
        });

        // Vullen recyclerview vlgns entity type
        switch (entityType){
            case SpecificData.ENTITY_TYPE_1:
                // Vullen met locations
                if (!viewModel.locationsEmpty()){
                    itemList.addAll(viewModel.getLocationItemList());
                }else {
                    addNewItem();
                }
                break;
            case SpecificData.ENTITY_TYPE_2:
                // Als het over meters gaat, dan moet de location gekend zijn
                // Vullen met meters die bij de location horen
                if (viewModel.getMeterList().size() > 0){
                    itemList.addAll(viewModel.getMeterItemList(viewModel.getLocationByName(locationSelection)));
                }
                break;
            default:
                break;
        }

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
                        Toast.makeText(ManageEntities.this,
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
                                        viewModel.getLocationByName(locationSelection)
                                ));
                                break;
                        }
                        // Refresh recyclerview
                        listEntitiesAdapter.setEntityType(entityType);
                        listEntitiesAdapter.setItemList(itemList);
                    }
                });
        helper.attachToRecyclerView(recyclerView);
        listEntitiesAdapter.setEntityType(entityType);
        listEntitiesAdapter.setItemList(itemList);
    }

    private void addNewItem(){
        Intent manIntent = new Intent(ManageEntities.this, EditEntity.class);
        manIntent.putExtra(SpecificData.ENTITY_TYPE, entityType);
        manIntent.putExtra(StaticData.EXTRA_INTENT_KEY_ACTION, StaticData.ACTION_NEW);
        manIntent.putExtra(SpecificData.LOCATION_SPIN, locationSelection);
        startActivity(manIntent);
    }
}
