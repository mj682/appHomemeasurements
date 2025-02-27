package be.hvwebsites.homemeasurements.helpers;

import java.util.ArrayList;
import java.util.List;

public class CommHelper {

    public CommHelper() {
    }

    public List<String> pealString(String inString){
        List<String> resultStrings = new ArrayList<>();
        Integer[] openPosition = new Integer[0];
        Integer[] closePosition = new Integer[0];
        int closePositionInt = 0;
        char openchar = '<';
        char closeChar = '>';

        // Scanstatus : open = true en close = false
        boolean scanStatus = false;

        // reset counters & resultstrings
        int openPosCounter = 0;
        int closePosCounter = 0;
        resultStrings.clear();

        // Scan inString and determine positions of openchar and closechar
        for (int i = 0; i < inString.length(); i++) {
            if ((inString.charAt(i) == openchar)
            && (!scanStatus)){
                // openchar found while scanstatus is close
                openPosition[openPosCounter] = i;
                openPosCounter++;
                scanStatus = true;
            } else if ((inString.charAt(i) == closeChar)
                    && (scanStatus)){
                // closechar found while scanstatus is open
                closePosition[closePosCounter] = i;
                closePosCounter++;
                scanStatus = false;
            }
        }

        // Determine strings between openchar en closechar
        for (int i = 0; i < openPosCounter ; i++) {
            closePositionInt = closePosition[i];
            if (closePositionInt > 0){
                resultStrings.add(inString.substring(openPosition[i], closePosition[i]));
            }else {
                resultStrings.add(inString.substring(openPosition[i]));
            }
        }

        return resultStrings;
    }

    public String packStrings(List<String> inStringList){
        String resultString = "";
        for (int i = 0; i < inStringList.size(); i++) {
            resultString = resultString.concat("<").concat(inStringList.get(i)).concat(">");
        }

        return resultString;
    }
}
