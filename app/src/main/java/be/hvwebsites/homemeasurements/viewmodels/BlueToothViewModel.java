package be.hvwebsites.homemeasurements.viewmodels;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;

import java.util.ArrayList;
import java.util.List;

public class BlueToothViewModel extends AndroidViewModel {
    // Lijst om bluetooth data in te zetten
    private List<String> fileString = new ArrayList<>();
/*
    private List<Shop> shopListBt = new ArrayList<>();
    private List<Product> productListBt = new ArrayList<>();
    private List<ProductInShop> productInShopListBt = new ArrayList<>();
    private List<Meal> mealListBt = new ArrayList<>();
    private List<ProductInMeal> productInMealListBt = new ArrayList<>();
    private List<MealInMeal> mealInMealListBt = new ArrayList<>();
*/

    public BlueToothViewModel(@NonNull Application application) {
        super(application);
    }

    public List<String> getFileString() {
        return fileString;
    }

    public void setFileString(List<String> fileString) {
        this.fileString = fileString;
    }

    /*
    public List<Shop> getShopListBt() {
        return shopListBt;
    }

    public List<Product> getProductListBt() {
        return productListBt;
    }

    public List<ProductInShop> getProductInShopListBt() {
        return productInShopListBt;
    }

    public List<Meal> getMealListBt() {
        return mealListBt;
    }

    public List<ProductInMeal> getProductInMealListBt() {
        return productInMealListBt;
    }

    public List<MealInMeal> getMealInMealListBt() {
        return mealInMealListBt;
    }
*/


}
