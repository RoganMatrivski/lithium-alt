package id.my.rgmtrv.lithium_alt.sync

import android.os.Bundle
import id.my.rgmtrv.lithium_alt.BaseActivity
import id.my.rgmtrv.lithium_alt.R

class SyncActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sync)
        setDisplayUpButton(true)
    }

    override fun onProStateChanged() {
        super.onProStateChanged()
        val fragment = supportFragmentManager.findFragmentById(R.id.content) as? SyncSettingsFragment
        fragment?.onProStateChanged()
    }
}
