package be.hvwebsites.homemeasurements.returninfo;

public class ReturnInfo {
    private int returnCode = 0;
    private String returnMessage;

    public ReturnInfo(int returnCode) {
        this.returnCode = returnCode;
        this.returnMessage = "ok";
    }

    public int getReturnCode() {
        return returnCode;
    }

    public void setReturnCode(int returnCode) {
        this.returnCode = returnCode;
    }

    public String getReturnMessage() {
        return returnMessage;
    }

    public void setReturnMessage(String returnMessage) {
        this.returnMessage = returnMessage;
    }
}
