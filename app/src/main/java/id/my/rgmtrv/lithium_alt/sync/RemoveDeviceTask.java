package id.my.rgmtrv.lithium_alt.sync;

import android.content.Context;
import id.my.rgmtrv.lithium_alt.util.AsyncHelper;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.model.File;
import java.io.IOException;

class RemoveDeviceTask extends AsyncHelper.Task<Boolean> {
    private Context mContext;
    private String mId;

    public RemoveDeviceTask(Context context, String str) {
        this.mContext = context.getApplicationContext();
        this.mId = str;
    }

    
    @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.Task
    public Boolean run() {
        GoogleSignInAccount lastSignedInAccount = GoogleSignIn.getLastSignedInAccount(this.mContext);
        if (lastSignedInAccount == null) {
            return false;
        }
        Drive driveBuildDriveService = SyncUtils.buildDriveService(this.mContext, lastSignedInAccount);
        try {
            for (File file : driveBuildDriveService.files().list().setSpaces("appDataFolder").setFields("files(id,name,mimeType)").execute().getFiles()) {
                if (this.mId.equals(file.getName())) {
                    try {
                        driveBuildDriveService.files().delete(file.getId()).execute();
                        break;
                    } catch (IOException e) {
                        e.printStackTrace();
                        return false;
                    }
                }
            }
            return true;
        } catch (IOException unused) {
            return false;
        }
    }
}
