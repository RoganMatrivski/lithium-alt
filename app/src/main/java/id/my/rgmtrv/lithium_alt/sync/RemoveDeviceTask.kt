package id.my.rgmtrv.lithium_alt.sync

import android.content.Context
import com.google.android.gms.auth.api.signin.GoogleSignIn
import id.my.rgmtrv.lithium_alt.util.AsyncHelper
import java.io.IOException

internal class RemoveDeviceTask(
    context: Context,
    private val mId: String
) : AsyncHelper.Task<Boolean>() {

    private val mContext: Context = context.applicationContext

    override fun run(): Boolean {
        val lastSignedInAccount = GoogleSignIn.getLastSignedInAccount(mContext) ?: return false
        val driveService = SyncUtils.buildDriveService(mContext, lastSignedInAccount)
        return try {
            val files = driveService.files().list()
                .setSpaces("appDataFolder")
                .setFields("files(id,name,mimeType)")
                .execute()
                .files ?: return true

            for (file in files) {
                if (mId == file.name) {
                    try {
                        driveService.files().delete(file.id).execute()
                        break
                    } catch (e: IOException) {
                        e.printStackTrace()
                        return false
                    }
                }
            }
            true
        } catch (unused: IOException) {
            false
        }
    }
}
