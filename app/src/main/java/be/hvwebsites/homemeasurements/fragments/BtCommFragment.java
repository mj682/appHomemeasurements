package be.hvwebsites.homemeasurements.fragments;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import java.util.ArrayList;
import java.util.List;

import be.hvwebsites.homemeasurements.CommunicationManager;
import be.hvwebsites.homemeasurements.MainActivity;
import be.hvwebsites.homemeasurements.ManageEntities;
import be.hvwebsites.homemeasurements.R;
import be.hvwebsites.homemeasurements.constants.ElectricityPriceType;
import be.hvwebsites.homemeasurements.constants.HomeService;
import be.hvwebsites.homemeasurements.constants.SpecificData;
import be.hvwebsites.homemeasurements.entities.EntityInterface;
import be.hvwebsites.homemeasurements.entities.Location;
import be.hvwebsites.homemeasurements.entities.Measurement;
import be.hvwebsites.homemeasurements.entities.Meter;
import be.hvwebsites.homemeasurements.helpers.CommHelper;
import be.hvwebsites.homemeasurements.helpers.IDNumber;
import be.hvwebsites.homemeasurements.returninfo.ReturnInfo;
import be.hvwebsites.homemeasurements.services.BluetoothService;
import be.hvwebsites.homemeasurements.services.BtDeviceListActivity;
import be.hvwebsites.homemeasurements.statics.StaticData;
import be.hvwebsites.homemeasurements.viewmodels.EntitiesViewModel;

public class BtCommFragment extends Fragment {
    private static final String TAG = "Bluetooth";
    private EntitiesViewModel viewModel;
    private String sendMsgProcessStatus;
    private String receiveMsgProcessStatus;
    private boolean btInitiated = false;
    private CommHelper commHelper;

    // Intent request codes
    private static final int REQUEST_CONNECT_DEVICE_SECURE = 1;
    private static final int REQUEST_CONNECT_DEVICE_INSECURE = 2;
    private static final int REQUEST_ENABLE_BT = 3;

    // Layout Views
    private ListView mConversationView;
    private TextView statusBar;
    private Button scanButton;
    private Button sendButton;
    private Button stopButton;
    private Button acceptButton;

    /* Name of the connected device */
    private String mConnectedDeviceName = null;

    /* Array adapter for the conversation thread */
    private ArrayAdapter<String> mConversationArrayAdapter;

    /* Local Bluetooth adapter */
    private BluetoothAdapter mBluetoothAdapter = null;

    /* Member object for the bluetooth services */
    private BluetoothService mBtService = null;

    /* Launcher for startforactivityresult */
    ActivityResultLauncher<Intent> mStartForResult;


    // TODO: nog op te kuisen
    private int iDToUpdate = StaticData.ITEM_NOT_FOUND;
    private String locationSelection = "";
    private RadioButton typeDag;
    private RadioButton typeNacht;
    private RadioButton typeExNacht;
    private TextView typeMeterLabel;
    private View tariefGroup;

    // Toegevoegd vanuit android tutorial
    // TODO: layout voor fragment aanmaken
    public BtCommFragment(){
        super(R.layout.fragment_meter_edit);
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
        return inflater.inflate(R.layout.fragment_meter_edit, container, false);
    }

    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Schermvelden definieren
        mConversationView = view.findViewById(R.id.in);
        statusBar = view.findViewById(R.id.btStatusBar);
        scanButton = view.findViewById(R.id.buttonScan);
        sendButton = view.findViewById(R.id.buttonSend);
        stopButton = view.findViewById(R.id.buttonStop);
        acceptButton = view.findViewById(R.id.buttonAcceptBtData);
        acceptButton.setVisibility(View.INVISIBLE);

        // Start bluetooth
        ReturnInfo resultBt = InitiateBluetooth();
        if (resultBt.getReturnCode() != 0) {
            Toast.makeText(getContext(),
                    resultBt.getReturnMessage(),
                    Toast.LENGTH_LONG).show();
            // Indien bluetooth initiated mislukt is, ga terug nr mainActivity
            Intent returnintent = new Intent(getContext(), MainActivity.class);
            startActivity(returnintent);
        } else {
            Toast.makeText(getContext(),
                    "Bluetooth initiated !",
                    Toast.LENGTH_LONG).show();
        }

        // TODO: opkuisenSchermvelden labels invullen
        /** NutMeter */
        TextView nutMeterLabel = view.findViewById(R.id.labelNut);
        nutMeterLabel.setText(SpecificData.LABEL_NUT_T2);
        // Radiobuttons nut meter
        RadioButton nutWater = view.findViewById(R.id.radioButton1);
        nutWater.setText(SpecificData.RADIOBUTTON_WATER_T2);
        nutWater.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onRadioButtonNutClicked(v);
            }
        });
        RadioButton nutElectricity = view.findViewById(R.id.radioButton2);
        nutElectricity.setText(SpecificData.RADIOBUTTON_ELECTRICITY_T2);
        nutElectricity.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onRadioButtonNutClicked(v);
            }
        });

        // Savebutton
        Button saveButton = view.findViewById(R.id.buttonSaveMeter);
        saveButton.setText(SpecificData.BUTTON_TOEVOEGEN);

        // Via het viewmodel uit de activity kan je over de data beschikken !
        viewModel = new ViewModelProvider(requireActivity()).get(EntitiesViewModel.class);

        // Wat zijn de argumenten die werden meegegeven
        // De actie
        String action = requireArguments().getString(StaticData.EXTRA_INTENT_KEY_ACTION);
        if (action.equals(StaticData.ACTION_UPDATE)){
            iDToUpdate = requireArguments().getInt(StaticData.EXTRA_INTENT_KEY_ID);
            // Bepaal geselecteerde meter obv meegegeven Id
            Meter meterToUpdate = viewModel.getMeterById(new IDNumber(iDToUpdate));
            // Vul Scherm in met gegevens vd bestaande meter
            EditText nameView = view.findViewById(R.id.editNameMeter);
            nameView.setText(meterToUpdate.getEntityName());
            // Radiobuttons invullen vlgns gegevens meter
            if (meterToUpdate.getHomeServiceType() == HomeService.WATER){
                nutWater.setChecked(true);
            }else {
                nutElectricity.setChecked(true);
                // type meter zichtbaar maken
                typeDag.setVisibility(View.VISIBLE);
                typeNacht.setVisibility(View.VISIBLE);
                typeExNacht.setVisibility(View.VISIBLE);
                typeMeterLabel.setVisibility(View.VISIBLE);
                tariefGroup.setVisibility(View.VISIBLE);
                // Bepalen welk type meter het is
                switch (meterToUpdate.getElectricityPriceType()){
                    case DAY:
                        typeDag.setChecked(true);
                        break;
                    case NIGHT:
                        typeNacht.setChecked(true);
                        break;
                    case EXCLUSIVE_NIGHT:
                        typeExNacht.setChecked(true);
                        break;
                    case OTHER:
                        break;
                }
            }
            saveButton.setText(SpecificData.BUTTON_AANPASSEN);
            // De locatie vd meter
            locationSelection = viewModel.getLocationById(meterToUpdate.getMeterLocationId()).getEntityName();
        }else {
            // new
            // De locatie vd meter
            locationSelection = requireArguments().getString(SpecificData.LOCATION_SPIN);
        }
        TextView locationMeter = view.findViewById(R.id.locationMeter);
        locationMeter.setText(locationSelection);

        // Als button ingedrukt wordt...
        saveButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Meter to save
                Meter meterToSave;
                // Schermvelden in meter to save steken
                EditText nameMeter = view.findViewById(R.id.editNameMeter);
                // Update = bestaande meter ; new = nieuwe meter
                if (action.equals(StaticData.ACTION_UPDATE)){
                    meterToSave = viewModel.getMeterById(new IDNumber(iDToUpdate));
//                    viewModel.getMeterById(new IDNumber(iDToUpdate)).setEntityName(String.valueOf(nameMeter.getText()));
                }else {
                    meterToSave = new Meter(viewModel.getBasedir(), false);
                    // Location bepalen voor de nieuwe meter obv de locationselection
                    Location meterLocation = viewModel.getLocationByName(locationSelection);
                    meterToSave.setMeterLocationId(meterLocation.getEntityId());
                }
                // Meter gegevens invullen/aanpassen
                meterToSave.setEntityName(String.valueOf(nameMeter.getText()));
                if (nutWater.isChecked()){
                    meterToSave.setHomeServiceType(HomeService.WATER);
                }else if (nutElectricity.isChecked()){
                    meterToSave.setHomeServiceType(HomeService.ELECTRICITY);
                }else {
                    meterToSave.setHomeServiceType(HomeService.OTHER);
                }
                if (typeDag.isChecked()){
                    meterToSave.setElectricityPriceType(ElectricityPriceType.DAY);
                }else if (typeNacht.isChecked()){
                    meterToSave.setElectricityPriceType(ElectricityPriceType.NIGHT);
                }else if (typeExNacht.isChecked()){
                    meterToSave.setElectricityPriceType(ElectricityPriceType.EXCLUSIVE_NIGHT);
                }else {
                    meterToSave.setElectricityPriceType(ElectricityPriceType.OTHER);
                }
                // Meter toevoegen/updaten in de meterlist
                if (action.equals(StaticData.ACTION_UPDATE)){
                    // Bepaal index vd meter die moet aangepast worden obv ID
                    int indexMeterToSave = viewModel.getMeterIndexById(new IDNumber(iDToUpdate));
                    if (indexMeterToSave != StaticData.ITEM_NOT_FOUND){
                        // indien index gevonden, replacen
                        viewModel.getMeterList().set(indexMeterToSave, meterToSave);
                    }else {
                        // Meterindex niet gevonden
                        boolean meterNietGevonden = true;
                    }
                }else {
                    // nieuwe meter toevoegen in de list
                    viewModel.getMeterList().add(meterToSave);
                }
                // Bewaren
                viewModel.storeMeters();
                // Terug gaan nr lijst
                Intent replyIntent = new Intent(getContext(), ManageEntities.class);
                replyIntent.putExtra(SpecificData.ENTITY_TYPE, SpecificData.ENTITY_NAME_2);
                replyIntent.putExtra(SpecificData.LOCATION_SPIN, locationSelection);
                startActivity(replyIntent);
            }
        });
    }

    private ReturnInfo InitiateBluetooth() {
        ReturnInfo returnInfo = new ReturnInfo(0);

        // Create bluetooth adapter
        mBluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        if (mBluetoothAdapter == null) {
            // Device doesn't support bluetooth
            returnInfo.setReturnCode(StaticData.BLUETOOTH_NOT_SUPPORTED);
            returnInfo.setReturnMessage("Device does not support bluetooth !");
            return returnInfo;
        }
        // Check if bluetooth is enabled
        if (!mBluetoothAdapter.isEnabled()) {
            /* docu from Android Studio ==> DEPRECIATED !!
            int REQUEST_ENABLE_BT = 0;
            Intent enableBtIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
            startActivity(enableBtIntent);
            startActivityForResult(enableBtIntent, REQUEST_ENABLE_BT);
            */
            // Permission checken om BluetoothAdapter te enablen
            String[] permissions = {
                    Manifest.permission.BLUETOOTH,
                    Manifest.permission.BLUETOOTH_ADVERTISE
            };
            if (ContextCompat.checkSelfPermission(CommunicationManager.this, Manifest.permission.BLUETOOTH_ADVERTISE)
                    == PackageManager.PERMISSION_DENIED){
                // Permissions not yet ok, request permissions
                ActivityCompat.requestPermissions(this, permissions, 0);
            }else  if(mBluetoothAdapter.enable()) {
                // Bluetooth enabled
            } else {
                returnInfo.setReturnCode(StaticData.BLUETOOTH_ENABLE_FAILED);
                returnInfo.setReturnMessage("Bluetooth enabling failed !");
                return returnInfo;
            }
        }
        // Bluetooth enabled
        // Definieer conversation array
        mConversationArrayAdapter = new ArrayAdapter<>(CommunicationManager.this, R.layout.message);
        mConversationView.setAdapter(mConversationArrayAdapter);

        // Initialize the scan button with a listener for click events
        scanButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                // Launch the DeviceListActivity to do scan and see devices and select a device to connect
                Intent serverIntent = new Intent(CommunicationManager.this, BtDeviceListActivity.class);
                mStartForResult.launch(serverIntent);
            }
        });
        // Vervang startActivityForResult(serverIntent, REQUEST_CONNECT_DEVICE_SECURE); is depreciated !
        mStartForResult = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult result) {
                        if (result.getResultCode() == Activity.RESULT_OK) {
                            Intent intent = result.getData();
                            // Handle the Intent with secure=true because REQUEST_CONNECT_DEVICE_SECURE
                            // Uit BtDeviceListActivity krijg je data terug vh te connecteren device
                            // intent bevat MAC-adres van het te connecteren device, hiermee kan je connecteren
                            connectDevice(intent, true);
                        }
                    }
                });

        // Initialize the send button with a listener for click events
        sendButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                // Start het versturen van de bestanden op
                String msg = "<send><files>";
                statusBar.setText(STATUS_BAR_BESTANDEN_VERSTUURD);
                sendMessage(msg);
            }
        });

        // Initialize the stop button with a listener for click events
        stopButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                // Stop bluetooth activiteiten en ga terug nr MainActivity
                mBtService.stop();
                // Permission checken om BluetoothAdapter te disablen
                String[] permissions = {
                        Manifest.permission.BLUETOOTH,
                        Manifest.permission.BLUETOOTH_ADVERTISE
                };
                if (ContextCompat.checkSelfPermission(CommunicationManager.this, Manifest.permission.BLUETOOTH_ADVERTISE)
                        == PackageManager.PERMISSION_DENIED){
                    // Permissions not yet ok, request permissions
                    ActivityCompat.requestPermissions(CommunicationManager.this, permissions, 0);
                }else  if(mBluetoothAdapter.disable()) {
                    // Bluetooth disabled
                } else {
                    Toast.makeText(CommunicationManager.this, "Bluetooth disabling failed !", Toast.LENGTH_SHORT).show();
                }
                Intent returnintent = new Intent(CommunicationManager.this, MainActivity.class);
                startActivity(returnintent);
            }
        });

        // Initialize the accept button with a listener
        acceptButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Accepteer wat er in bluetooth data zit
                // TODO: blueToothViewModel activeren
                acceptBtData();
                // TODO: viewmodel hier verwijderen als blueToothViewmodel geactiveerd wordt
                //viewModel.forceBtData(baseDir);

                statusBar.setText(STATUS_BAR_BESTANDEN_BEWAREN);
                mConversationArrayAdapter.add("Bluetooth data accepted & saved in " + baseSwitch);
            }
        });

        // Initialize the BluetoothService to perform bluetooth connections
        mBtService = new BluetoothService(CommunicationManager.this, mHandler);

        // To be discoverable
        ensureDiscoverable();
        mConversationArrayAdapter.add("Device is now visible for other bluetooth devices for 5 min");

        // start listening
        mBtService.start();

        return returnInfo;
    }

    public void acceptBtData(){
        // TODO: Bluetooth data accepteren en stockeren in de eigen bestanden
        if (blueToothViewModel.getFileString().size() > 0){
            // TODO: Er zijn fileStrings te accepteren
//            viewModel.fillShopListWithOtherShopList(blueToothViewModel.getShopListBt());
        }
/*
        if (blueToothViewModel.getProductListBt().size() > 0){
            // Er zijn producten te accepteren
            viewModel.fillProdListWithOtherProdList(blueToothViewModel.getProductListBt());
        }
        if (blueToothViewModel.getProductInShopListBt().size() > 0){
            // Er zijn prodinshops te accepteren
            viewModel.fillProdInShopListWithOtherList(blueToothViewModel.getProductInShopListBt());
        }
        if (blueToothViewModel.getMealListBt().size() > 0){
            // Er zijn gerechten te accepteren
            viewModel.fillMealListWithOtherMealList(blueToothViewModel.getMealListBt());
        }
        if (blueToothViewModel.getProductInMealListBt().size() > 0){
            // Er zijn prodinmeals te accepteren
            viewModel.fillProdInMealListWithOtherList(blueToothViewModel.getProductInMealListBt());
        }
        if (blueToothViewModel.getMealInMealListBt().size() > 0){
            // Er zijn mealinmeals te accepteren
            viewModel.fillMealInMealListWithOtherList(blueToothViewModel.getMealInMealListBt());
        }
*/
        boolean debug = true;
    }

    /*** Makes this device discoverable for 300 seconds (5 minutes).*/
    private void ensureDiscoverable() {
        String[] permissions = {
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_SCAN
        };
        if (ContextCompat.checkSelfPermission(CommunicationManager.this, Manifest.permission.BLUETOOTH_SCAN)
                == PackageManager.PERMISSION_DENIED){
            // Permissions not yet ok, request permissions
            ActivityCompat.requestPermissions(CommunicationManager.this, permissions, 0);
        }else  if(mBluetoothAdapter.getScanMode() !=
                BluetoothAdapter.SCAN_MODE_CONNECTABLE_DISCOVERABLE) {
            Intent discoverableIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE);
            discoverableIntent.putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300);
            startActivity(discoverableIntent);
        } else {
            Toast.makeText(CommunicationManager.this, "Bluetooth getScanMode failed !", Toast.LENGTH_SHORT).show();
        }
    }

    /** Sends a message.
     * @param message A string of text to send. */
    private void sendMessage(String message) {
        // Check that we're actually connected before trying anything
        if (mBtService.getState() != BluetoothService.STATE_CONNECTED) {
            Toast.makeText(CommunicationManager.this, R.string.not_connected, Toast.LENGTH_SHORT).show();
            return;
        }

        // Check that there's actually something to send
        if ((message.length() > 0)
                && (!entityToSend.equals(StaticData.EMPTY_STRING))) {
            // Get the message bytes and tell the BluetoothService to write
            byte[] send = message.getBytes();
            mBtService.write(send);
        }
    }

    /*** TODO: Updates the status on the action bar.
     * @param resId a string resource ID */
    private void setStatus(int resId) {
        if (getActionBar() != null){
            getActionBar().setSubtitle(resId);
        }
    }

    /*** Updates the status on the action bar.
     * @param subTitle status */
    private void setStatus(CharSequence subTitle) {
        getActionBar().setSubtitle(subTitle);
    }

    /** The Handler that gets information back from the BluetoothService */
    private final Handler mHandler = new Handler(Looper.getMainLooper()){
        @Override
        public void handleMessage(Message msg) {
            FragmentActivity activity = CommunicationManager.this;
            switch (msg.what) {
                case StaticData.MESSAGE_STATE_CHANGE:
                    switch (msg.arg1) {
                        case BluetoothService.STATE_CONNECTED:
                            //setStatus(R.string.title_connected_to);
                            statusBar.setText(STATUS_BAR_CONNECTED_TO);
                            //mConversationArrayAdapter.clear();
                            break;
                        case BluetoothService.STATE_CONNECTING:
                            //setStatus(R.string.title_connecting);
                            statusBar.setText(STATUS_BAR_CONNECTING);
                            break;
                        case BluetoothService.STATE_LISTEN:
                        case BluetoothService.STATE_NONE:
                            //setStatus(R.string.title_not_connected);
                            statusBar.setText(STATUS_BAR_NOT_CONNECTED);
                            break;
                    }
                    break;
                case StaticData.MESSAGE_WRITE:
                    byte[] writeBuf = (byte[]) msg.obj;
                    // construct a string from the buffer
                    String writeMessage = new String(writeBuf);
                    mConversationArrayAdapter.add("Me:  " + writeMessage);
                    break;
                case StaticData.MESSAGE_READ:
                    // Hier wordt de data ontvangen
                    byte[] readBuf = (byte[]) msg.obj;
                    // construct a string from the valid bytes in the buffer
                    String readMessage = new String(readBuf, 0, msg.arg1);
                    mConversationArrayAdapter.add(mConnectedDeviceName + ":  " + readMessage);
                    // Verwerk message
                    processMsgReceived(readMessage);
                    break;
                case StaticData.MESSAGE_DEVICE_NAME:
                    // save the connected device's name
                    mConnectedDeviceName = msg.getData().getString(StaticData.DEVICE_NAME);
                    if (null != activity) {
                        Toast.makeText(activity, "Connected to "
                                + mConnectedDeviceName, Toast.LENGTH_SHORT).show();
                        mConversationArrayAdapter.add("Connected to " + mConnectedDeviceName);
                    }
                    break;
                case StaticData.MESSAGE_TOAST:
                    if (null != activity) {
                        Toast.makeText(activity, msg.getData().getString(StaticData.TOAST),
                                Toast.LENGTH_SHORT).show();
                    }
                    break;
                case StaticData.MESSAGE_CONVERSATION_AREA:
                    if (null != activity) {
                        mConversationArrayAdapter.add(msg.getData().getString(StaticData.CONVERSATION_MSG));
                    }
                    break;
            }
        }
    };

    private void processMsgReceived(String message){
        /** Verwerkt de binnengekomen message patronen
         Patroon verstuur: <send><start>
         Patroon verstuur: <send><entity name><entity data...>
         Patroon verstuur: <send><entity name><end>
         Patroon verstuur: <send><end>
         Patroon ontvang: <rec><start>
         Patroon ontvang: <rec><entity name><line1>
         Patroon ontvang: <rec><entity name><end>
         Patroon ontvang: <rec><end>
         */
        /** Volgend stuk ontvangt en verwerkt een send msg en verstuurt een rec msg */

        EntityInterface entityInterface = new EntityInterface();
        boolean sendReceived = false;
        boolean recReceived = false;
        List<String> msgStrings = new ArrayList<>();
        List<String> entityData = new ArrayList<>();
        int nbrEntityLines = 0;

        // Eerste pealing
        msgStrings = commHelper.pealString(message);

        // Detecteer richting
        if (msgStrings.get(0).equals(SEND)){
            // Verwerk Send msg
            if (msgStrings.get(1).equals(START)){
                // Verwerk send start msg
                // Vlaggen zetten
                sendReceived = true;
                recReceived = false;
                sendMsgProcessStatus = SEND_STATUS_START;
                // Rec start msg aanmaken en terugsturen
                sendMessage("<rec><start>");
            }
            if ((!msgStrings.get(1).equals(START))
                    && (!msgStrings.get(1).equals(END))
                    && (!msgStrings.get(2).equals(END))){
                // Verwerk send entity msg
                // Vlaggen zetten
                sendReceived = true;
                recReceived = false;
                sendMsgProcessStatus = SEND_STATUS_SENDING;
                // Entity bepalen
                String entityReceived = msgStrings.get(1);
                // Afhankelijk van entity, ontvangen entity data verwerken
                // Tweede pealing
                entityData = commHelper.pealString(msgStrings.get(2));
                // Ontvangen data in EntityInterface steken
                entityInterface.addEntity(entityToReceive, entityData);
                //nbrEntityLines++;

                // Rec entity line msg aanmaken en terugsturen
                sendMessage("<rec><".concat(entityReceived).concat("><line").concat(String.valueOf(nbrEntityLines)).concat(">"));
            }
            if ((!msgStrings.get(1).equals(START))
                    && (!msgStrings.get(1).equals(END))
                    && (msgStrings.get(2).equals(END))){
                // Verwerk send entity msg
                // Vlaggen zetten
                sendReceived = true;
                recReceived = false;
                sendMsgProcessStatus = SEND_STATUS_SENDING;
                // Entity bepalen
                String entityReceived = msgStrings.get(1);
                // Rec entity end msg aanmaken en terugsturen
                sendMessage("<rec><".concat(entityReceived).concat("><end>"));
            }
            if (msgStrings.get(1).equals(END)){
                // Verwerk send end msg
                // Vlaggen zetten
                sendMsgProcessStatus = SEND_STATUS_END;
                sendReceived = false;
                // Versturen van send end ontvangen
                sendMessage("<rec><end>");
                statusBar.setText(STATUS_BAR_BESTANDEN_ONTVANGEN);
                // Als er iets ontvangen is in bluetooth data dan kan dat geaccepteerd worden
                acceptButton.setVisibility(View.VISIBLE);
            }
        }



/*
        String[] btLineContent = message.split("<");
        for (int i = 0; i < btLineContent.length; i++) {
            if (btLineContent[i].matches("send.*")){
                sendReceived = true;
                recReceived = false;
                sendMsgProcessStatus = SEND_STATUS_START;
            }
            if (sendReceived && btLineContent[i].matches("files.*")){
                sendMsgProcessStatus = SEND_STATUS_SENDING;
                // bluetooth bestanden clearen
                blueToothViewModel.getFileString().clear();
                viewModel.getShopListBt().clear();
                viewModel.getProductListBt().clear();
                viewModel.getProductInShopListBt().clear();

                // Versturen van send files ontvangen
                sendMessage("<rec><files>");
            }
            if (sendReceived && btLineContent[i].matches("entity.*")){
                sendMsgProcessStatus = SEND_STATUS_SENDING;
                // Het entity dat je ga ontvangen
                entityToReceive = btLineContent[i+2];

                // Versturen van send files ontvangen
                sendMessage("<rec><entity>".concat(entityToReceive));
            }
            if (sendReceived && btLineContent[i].matches(entityToReceive.concat(".*"))){
                sendMsgProcessStatus = SEND_STATUS_SENDING;
                // Er volgt een lineString ve EntityToReceive, we gaan dit gewoon binnenpakken
                //  zonder te vertalen. Hoe gaan we dit doen ???? Tot hier
                blueToothViewModel.getFileString().add(btLineContent[i+2]);



                Shop shopreceived = new Shop();
                shopreceived.setBtContent(btLineContent[i+2], btLineContent[i+3]);
                // Toevoegen aan de bluetooth shoplist
                // blueToothViewModel activeren
                //blueToothViewModel.getShopListBt().add(shopreceived);
                // iewmodel hier verwijderen als blueToothViewmodel geactiveerd wordt
                viewModel.getShopListBt().add(shopreceived);

                // Versturen van lineString ontvangen <rec><shoplist><0: index in arraylist><shopnaam>
                int index = Integer.parseInt(btLineContent[i+1].replace(">", ""));
                String indexString = String.valueOf(index);
                String msg = "<rec><shoplist><";
                msg = msg.concat(indexString);
                msg = msg.concat("><");
                msg = msg.concat(shopreceived.getEntityName());
                msg = msg.concat(">");
                sendMessage(msg);
            }
            if (sendReceived && btLineContent[i].matches("endshoplist.*")){
                sendMsgProcessStatus = SEND_STATUS_SENDING;
                // Versturen van send endshoplist ontvangen
                sendMessage("<rec><endshoplist>");
            }
            if (sendReceived && btLineContent[i].matches("prodlist.*")){
                sendMsgProcessStatus = SEND_STATUS_SENDING;
                // Er volgt een product uit de productlist
                Product productReceived = new Product();
                productReceived.setBtContent(btLineContent[i+2], btLineContent[i+3], btLineContent[i+4],
                        btLineContent[i+5], btLineContent[i+6], btLineContent[i+7], btLineContent[i+8]);

                // Toevoegen aan de locale productlist
                // blueToothViewModel activeren
                //blueToothViewModel.getProductListBt().add(productReceived);
                // viewmodel hier verwijderen als blueToothViewmodel geactiveerd wordt
                viewModel.getProductListBt().add(productReceived);
                // Versturen van productlist ontvangen
                int index = Integer.parseInt(btLineContent[i+1].replace(">", ""));
                String indexString = String.valueOf(index);
                String msg = "<rec><prodlist><";
                msg = msg.concat(indexString);
                msg = msg.concat("><");
                msg = msg.concat(productReceived.getEntityName());
                msg = msg.concat(">");
                sendMessage(msg);
            }
            if (sendReceived && btLineContent[i].matches("endprodlist.*")){
                sendMsgProcessStatus = SEND_STATUS_SENDING;
                // Versturen van send endprodlist ontvangen
                sendMessage("<rec><endprodlist>");
            }
            if (sendReceived && btLineContent[i].matches("shopprod.*")){
                sendMsgProcessStatus = SEND_STATUS_SENDING;
                // Let op doordat de constructor vn ProductInShop eerst de productID verwacht
                // en dan de ShopID, moet btLineContent3 voor 2 meegegeven worden
                ProductInShop productInShopRec = new ProductInShop(
                        new IDNumber(btLineContent[i+3].replace(">", "")),
                        new IDNumber(btLineContent[i+2].replace(">", ""))
                );
                // Toevoegen aan de locale prodshoplist
                // blueToothViewModel activeren
                //blueToothViewModel.getProductInShopListBt().add(productInShopRec);
                // viewmodel hier verwijderen als blueToothViewmodel geactiveerd wordt
                viewModel.getProductInShopListBt().add(productInShopRec);
                // Versturen van prodshops ontvangen
                int index = Integer.parseInt(btLineContent[i+1].replace(">", ""));
                String indexString = String.valueOf(index);
                String msg = "<rec><shopprod><";
                msg = msg.concat(indexString);
                msg = msg.concat(">");
                sendMessage(msg);
            }
            if (sendReceived && btLineContent[i].matches("endshopprod.*")){
                sendMsgProcessStatus = SEND_STATUS_SENDING;
                // Versturen van send endshopprod ontvangen
                sendMessage("<rec><endshopprod>");
            }
            if (sendReceived && sendMsgProcessStatus.equals(SEND_STATUS_START) && btLineContent[i].matches("end.*")){
                sendMsgProcessStatus = SEND_STATUS_END;
                sendReceived = false;
                // Versturen van send end ontvangen
                sendMessage("<rec><end>");
                statusBar.setText(STATUS_BAR_BESTANDEN_ONTVANGEN);
                // Als er iets ontvangen is in bluetooth data dan kan dat geaccepteerd worden
                acceptButton.setVisibility(View.VISIBLE);
            }
*/
        // TODO: we zijn tot hier
        /** Volgend stuk ontvangt en verwerkt een rec msg en verstuurt evt de volgende send msg */

        if (msgStrings.get(0).equals(RECEIVE)){
            // Verwerk Rec msg
            if (msgStrings.get(1).equals(START)){
                // Verwerk rec start msg
                // Vlaggen zetten
                sendReceived = false;
                recReceived = true;
                receiveMsgProcessStatus = REC_STATUS_START;

                // TODO: Send entity data msg aanmaken en terugsturen
                // TODO: Bepaal eerste entity om op te sturen
                for (int i = 0; i < entityInterface.getEntityList().size(); i++) {
                    sw
                }
                String msg = "<send><".concat(entityToReceive).concat("><");
                msg = msg.concat(viewModel.getShopList().get(0)
                        .getAttributesForBtMsg());
                sendMessage(msg);
            }
            if ((!msgStrings.get(1).equals(START))
                    && (!msgStrings.get(1).equals(END))
                    && (!msgStrings.get(2).equals(END))){
                // Verwerk send entity msg
                // Vlaggen zetten
                sendReceived = true;
                recReceived = false;
                sendMsgProcessStatus = SEND_STATUS_SENDING;
                // Entity bepalen
                String entityReceived = msgStrings.get(1);
                // Afhankelijk van entity, ontvangen entity data verwerken
                switch (entityReceived){
                    case SpecificData.ENTITY_NAME_1:
                        // Tweede pealing
                        entityData = commHelper.pealString(msgStrings.get(2));
                        viewModel.getLocationList().add(new Location(entityData));
                        nbrEntityLines++;
                        break;
                    case SpecificData.ENTITY_NAME_2:
                        // Tweede pealing
                        entityData = commHelper.pealString(msgStrings.get(2));
                        viewModel.getMeterList().add(new Meter(entityData));
                        nbrEntityLines++;
                        break;
                    case SpecificData.ENTITY_NAME_3:
                        // Tweede pealing
                        entityData = commHelper.pealString(msgStrings.get(2));
                        viewModel.getMeasurementList().add(new Measurement(entityData));
                        nbrEntityLines++;
                        break;
                    default:
                        break;
                }
                // Rec entity line msg aanmaken en terugsturen
                sendMessage("<rec><".concat(entityReceived).concat("><line").concat(String.valueOf(nbrEntityLines)).concat(">"));
            }
            if ((!msgStrings.get(1).equals(START))
                    && (!msgStrings.get(1).equals(END))
                    && (msgStrings.get(2).equals(END))){
                // Verwerk send entity msg
                // Vlaggen zetten
                sendReceived = true;
                recReceived = false;
                sendMsgProcessStatus = SEND_STATUS_SENDING;
                // Entity bepalen
                String entityReceived = msgStrings.get(1);
                // Rec entity end msg aanmaken en terugsturen
                sendMessage("<rec><".concat(entityReceived).concat("><end>"));
            }
            if (msgStrings.get(1).equals(END)){
                // Verwerk send end msg
                // Vlaggen zetten
                sendMsgProcessStatus = SEND_STATUS_END;
                sendReceived = false;
                // Versturen van send end ontvangen
                sendMessage("<rec><end>");
                statusBar.setText(STATUS_BAR_BESTANDEN_ONTVANGEN);
                // Als er iets ontvangen is in bluetooth data dan kan dat geaccepteerd worden
                acceptButton.setVisibility(View.VISIBLE);
            }
        }
        if (btLineContent[i].matches("rec.*")){
            sendReceived = false;
            recReceived = true;
            receiveMsgProcessStatus = REC_STATUS_START;
        }
        if (recReceived && btLineContent[i].matches("files.*")){
            receiveMsgProcessStatus = REC_STATUS_SENDING;
            // de eerste uit shoplist mag gestuurd worden
            String msg = "<send><shoplist><0><";
            msg = msg.concat(viewModel.getShopList().get(0)
                    .getAttributesForBtMsg());
            sendMessage(msg);
        }
        if (recReceived && btLineContent[i].matches("shoplist.*")){
            receiveMsgProcessStatus = REC_STATUS_SENDING;
            // de volgende mag gestuurd worden
            int volgendeIndex = Integer.parseInt(btLineContent[i+1].replace(">", ""))+1;
            // is er nog een volgende ?
            String msg = "<send><";
            if (viewModel.getShopList().size()>volgendeIndex){
                String vlgndIndex = String.valueOf(volgendeIndex);
                msg = msg.concat("shoplist><");
                msg = msg.concat(vlgndIndex);
                msg = msg.concat("><");
                msg = msg.concat(viewModel.getShopList().get(volgendeIndex)
                        .getAttributesForBtMsg());
            }else {
                //Einde vd shoplist Patroon3 verstuur: <send><endshoplist>
                msg = msg.concat("endshoplist>");
            }
            sendMessage(msg);
        }
        if (recReceived && btLineContent[i].matches("endshoplist.*")){
            receiveMsgProcessStatus = REC_STATUS_SENDING;
            // de eerste uit prodlist mag gestuurd worden
            // Patroon4 verstuur: <send><prodlist><0><productID><productnaam><preferredshopID><toBuy><wanted><cooled>
            String msg = "<send><prodlist><0><";
            // Message wordt samengesteld door een method vn Product: getProductAttributesForBtMsg
            msg = msg.concat(viewModel.getProductList().get(0)
                    .getProductAttributesForBtMsg());
            sendMessage(msg);
        }
        if (recReceived && btLineContent[i].matches("prodlist.*")){
            receiveMsgProcessStatus = REC_STATUS_SENDING;
            // de volgende mag gestuurd worden
            int volgendeIndex = Integer.parseInt(btLineContent[i+1].replace(">", ""))+1;
            // is er nog een volgende ?
            String msg = "<send><";
            if (viewModel.getProductList().size() > volgendeIndex){
                String vlgndIndex = String.valueOf(volgendeIndex);
                msg = msg.concat("prodlist><");
                msg = msg.concat(vlgndIndex);
                msg = msg.concat("><");
                // Message wordt samengesteld door een method vn Product: getProductAttributesForBtMsg
                msg = msg.concat(viewModel.getProductList().get(volgendeIndex).getProductAttributesForBtMsg());
            }else {
                //Einde vd prodlist Patroon5 verstuur: <send><endprodlist>
                msg = msg.concat("endprodlist>");
            }
            sendMessage(msg);
        }
        if (recReceived && btLineContent[i].matches("endprodlist.*")){
            receiveMsgProcessStatus = REC_STATUS_SENDING;
            // de eerste uit prodshop mag gestuurd worden
            // Patroon6 verstuur: <send><shopprod><0: index in arraylist><shopID><productID>
            String msg = "<send><shopprod><0><";
            msg = msg.concat(viewModel.getProductInShopList().get(0).getFirstID().getIdString());
            msg = msg.concat("><");
            msg = msg.concat(viewModel.getProductInShopList().get(0).getSecondID().getIdString());
            msg = msg.concat(">");
            sendMessage(msg);
        }
        if (recReceived && btLineContent[i].matches("shopprod.*")){
            receiveMsgProcessStatus = REC_STATUS_SENDING;
            // de volgende mag gestuurd worden
            int volgendeIndex = Integer.parseInt(btLineContent[i+1].replace(">", ""))+1;
            // is er nog een volgende ?
            String msg = "<send><";
            if (viewModel.getProductInShopList().size() > volgendeIndex){
                String vlgndIndex = String.valueOf(volgendeIndex);
                msg = msg.concat("shopprod><");
                msg = msg.concat(vlgndIndex);
                msg = msg.concat("><");
                msg = msg.concat(viewModel.getProductInShopList().get(volgendeIndex).getFirstID().getIdString());
                msg = msg.concat("><");
                msg = msg.concat(viewModel.getProductInShopList().get(volgendeIndex).getSecondID().getIdString());
                msg = msg.concat(">");
            }else {
                //Einde vd shopprod list en einde vn send operatie verstuur: <send><end>
                msg = msg.concat("endshopprod>");
            }
            sendMessage(msg);
        }
        if (recReceived && btLineContent[i].matches("endshopprod.*")){
            receiveMsgProcessStatus = REC_STATUS_SENDING;
            // Patroon8 verstuur: <send><end>
            String msg = "<send><end>";
            sendMessage(msg);
        }
        // TODO: zenden van meals en prodinmeals en mealinmeals is nog niet ok
        if (recReceived && receiveMsgProcessStatus.equals(REC_STATUS_START) &&
                btLineContent[i].matches("end.*")){
            receiveMsgProcessStatus = REC_STATUS_END;
            recReceived = false;
        }
    }
}

    /** Establish connection with other device
     * @param data   An {@link Intent} with {@link BtDeviceListActivity#EXTRA_DEVICE_ADDRESS} extra.
     * @param secure Socket Security type - Secure (true) , Insecure (false) */
    private void connectDevice(Intent data, boolean secure) {
        // Get the device MAC address
        Bundle extras = data.getExtras();
        if (extras == null) {
            return;
        }
        String address = extras.getString(BtDeviceListActivity.EXTRA_DEVICE_ADDRESS);
        // Get the BluetoothDevice object
        BluetoothDevice device = mBluetoothAdapter.getRemoteDevice(address);
        // Attempt to connect to the device
        mBtService.connect(device, secure);
    }

    public void onRadioButtonNutClicked(View view) {
        // Is the button now checked?
        boolean checked = ((RadioButton) view).isChecked();

        // Check which radio button was clicked
        switch(view.getId()) {
            case R.id.radioButton1:
                // Water is gekozen
                if (checked){
                    typeDag.setVisibility(View.GONE);
                    typeNacht.setVisibility(View.GONE);
                    typeExNacht.setVisibility(View.GONE);
                    typeMeterLabel.setVisibility(View.GONE);
                    tariefGroup.setVisibility(View.GONE);
                    boolean debug = false;
                }
                break;
            case R.id.radioButton2:
                // Elektriciteit is gekozen
                if (checked){
                    // Elektriciteit is checked
                    // Radiobuttons type meter
                    typeDag.setVisibility(View.VISIBLE);
                    typeNacht.setVisibility(View.VISIBLE);
                    typeExNacht.setVisibility(View.VISIBLE);
                    typeMeterLabel.setVisibility(View.VISIBLE);
                    tariefGroup.setVisibility(View.VISIBLE);
                    boolean debug = true;
                }
                break;
        }
    }

    public void onRadioButtonTypeClicked(View view) {
        // Is the button now checked?
        boolean checked = ((RadioButton) view).isChecked();

        // Check which radio button was clicked
        switch(view.getId()) {
            case R.id.radioButton3:
                if (checked)
                    // Dag is gekozen
                    break;
            case R.id.radioButton4:
                if (checked)
                    // Nacht is gekozen
                    break;
            case R.id.radioButton5:
                if (checked)
                    // XNacht is gekozen
                    break;
        }
    }
}
