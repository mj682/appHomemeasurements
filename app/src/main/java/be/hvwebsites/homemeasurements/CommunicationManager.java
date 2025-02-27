package be.hvwebsites.homemeasurements;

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
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProvider;

import java.util.ArrayList;
import java.util.List;

import be.hvwebsites.homemeasurements.constants.SpecificData;
import be.hvwebsites.homemeasurements.entities.EntityInterface;
import be.hvwebsites.homemeasurements.entities.Location;
import be.hvwebsites.homemeasurements.entities.Measurement;
import be.hvwebsites.homemeasurements.entities.Meter;
import be.hvwebsites.homemeasurements.helpers.CommHelper;
import be.hvwebsites.homemeasurements.returninfo.ReturnInfo;
import be.hvwebsites.homemeasurements.services.BluetoothService;
import be.hvwebsites.homemeasurements.services.BtDeviceListActivity;
import be.hvwebsites.homemeasurements.statics.StaticData;
import be.hvwebsites.homemeasurements.viewmodels.BlueToothViewModel;
import be.hvwebsites.homemeasurements.viewmodels.EntitiesViewModel;
import be.hvwebsites.shopping.entities.Product;
import be.hvwebsites.shopping.entities.ProductInShop;

public class CommunicationManager extends AppCompatActivity {
    private EntitiesViewModel viewModel;
    private BlueToothViewModel blueToothViewModel;
    private String baseDir;
    private String baseSwitch;
    private String entityToSend = "";
    private String entityToReceive = "";
    private String sendMsgProcessStatus = SEND_STATUS_NONE;
    private String receiveMsgProcessStatus = REC_STATUS_NONE;
    private boolean btInitiated = false;
    private CommHelper commHelper;

    // Communication keywords statics
    private static final String SEND = "send";
    private static final String RECEIVE = "rec";
    private static final String START = "start";
    private static final String END = "end";

    // Send Message Process Statusses
    private static final String SEND_STATUS_NONE = "Zend status none";
    private static final String SEND_STATUS_START = "Zend status start";
    private static final String SEND_STATUS_SENDING = "Zend status sending";
    private static final String SEND_STATUS_END = "Zend status eindstap";
    private static final String SEND_STATUS_FILES = "Zend status stap files";
    private static final String SEND_STATUS_SHOPS = "Zend status stap shoplist";
    private static final String SEND_STATUS_ENDSHOPS = "Zend status stap endshoplist";
    private static final String SEND_STATUS_PRODUCTS = "Zend status stap productlist";
    private static final String SEND_STATUS_ENDPRODUCTS = "Zend status stap endproductlist";
    private static final String SEND_STATUS_PRODSHOPS = "Zend status stap products in shops";
    private static final String SEND_STATUS_ENDPRODSHOPS = "Zend status stap end products in shops";

    // Receive Message Process Statusses
    private static final String REC_STATUS_NONE = "Receive status none";
    private static final String REC_STATUS_START = "Receive status start";
    private static final String REC_STATUS_SENDING = "Receive status sending";
    private static final String REC_STATUS_END = "Receive status eindstap";
    private static final String REC_STATUS_FILES = "Receive status stap files";
    private static final String REC_STATUS_SHOPS = "Receive status stap shoplist";
    private static final String REC_STATUS_PRODUCTS = "Receive status stap productlist";
    private static final String REC_STATUS_PRODSHOPS = "Receive status stap products in shops";

    // Status bar Texts
    private static final String STATUS_BAR_DATA_OPHALEN = "Data ophalen";
    private static final String STATUS_BAR_DATA_OPGEHAALD = "Data opgehaald";
    private static final String STATUS_BAR_BESTANDEN_VERSTUURD = "Bestanden worden verstuurd...";
    private static final String STATUS_BAR_BESTANDEN_BEWAREN = "Bestanden worden bewaard...";
    private static final String STATUS_BAR_BESTANDEN_ONTVANGEN = "Bestanden ontvangen";
    private static final String STATUS_BAR_CONNECTED_TO = "Connected to";
    private static final String STATUS_BAR_CONNECTING = "Connecting... ";
    private static final String STATUS_BAR_NOT_CONNECTED = "Not connected";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bluetooth_com);

        // Intent definieren
        Intent newItemIntent = getIntent();
        baseSwitch = newItemIntent.getStringExtra(StaticData.EXTRA_INTENT_KEY_FILE_BASE);
        if (baseSwitch == null){
            baseSwitch = StaticData.FILE_BASE_EXTERNAL;
        }

        // Bestanden ophalen
        // Get a viewmodel from the viewmodelproviders
        //statusBar.setText(STATUS_BAR_DATA_OPHALEN);
        viewModel = new ViewModelProvider(this).get(EntitiesViewModel.class);
        // Basis directory definitie bepalen
        baseDir = "";
        if (baseSwitch.equals(StaticData.FILE_BASE_INTERNAL)){
            baseDir = getBaseContext().getFilesDir().getAbsolutePath();
        }else {
            baseDir = getBaseContext().getExternalFilesDir(null).getAbsolutePath();
        }
        // Initialize viewmodel mt basis directory (data wordt opgehaald in viewmodel)
        ReturnInfo viewModelStatus = viewModel.initializeViewModel(baseDir);
        if (viewModelStatus.getReturnCode() < 0) {
            Toast.makeText(CommunicationManager.this,
                    "Ophalen data is mislukt",
                    Toast.LENGTH_LONG).show();
        }
    }

}