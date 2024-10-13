package com.example.app

import android.content.Intent
import android.net.nsd.NsdManager
import android.net.nsd.NsdManager.DiscoveryListener
import android.net.nsd.NsdServiceInfo
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.getSystemService
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.app.databinding.ActivityMainBinding
import com.example.app.databinding.ItemLayoutBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val serviceInfos = mutableListOf<NsdServiceInfo>()
    private val deviceAdapter by lazy { DeviceAdapter(nsdManager) }
    private val nsdManager by lazy { getSystemService<NsdManager>()!! }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.devices.adapter = deviceAdapter
        binding.devices.layoutManager = LinearLayoutManager(this)
        discoverServices()
    }


    inner class DeviceAdapter(val nsdManager: NsdManager) : ListAdapter<NsdServiceInfo, DeviceAdapter.ViewHolder>(object : DiffUtil.ItemCallback<NsdServiceInfo>() {
        override fun areItemsTheSame(oldItem: NsdServiceInfo, newItem: NsdServiceInfo) = true
        override fun areContentsTheSame(oldItem: NsdServiceInfo, newItem: NsdServiceInfo) = oldItem.serviceName == newItem.serviceName
    }) {


        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemLayoutBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return ViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = getItem(position)
            holder.bind(item)
        }

        inner class ViewHolder(private val binding: ItemLayoutBinding) : RecyclerView.ViewHolder(binding.root) {
            fun toString(serviceInfo: NsdServiceInfo?): String {
                return """
                        name:${serviceInfo?.serviceName}
                        type:${serviceInfo?.serviceType}
                        host:${serviceInfo?.host}
                        port:${serviceInfo?.port}
                    """.trimIndent()
            }

            fun bind(serviceInfo: NsdServiceInfo) {
                binding.content.text = toString(serviceInfo)
                binding.resolve.setOnClickListener {
                    nsdManager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                        private val TAG = "ResolveListener"
                        override fun onResolveFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {
                            Log.d(TAG, "onResolveFailed:${serviceInfo} ${errorCode} ")
                        }

                        override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                            Log.d(TAG, "onServiceResolved:${serviceInfo} ")
                            lifecycleScope.launch(Dispatchers.Main) {
                                val index = serviceInfos.indexOfFirst { it.serviceName == serviceInfo.serviceName }
                                serviceInfos[index] = serviceInfo
                                deviceAdapter.submitList(serviceInfos)
                                deviceAdapter.notifyDataSetChanged()
                            }
                        }
                    })
                }
                binding.connect.setOnClickListener {
                    val intent = Intent(binding.root.context, ClientActivity::class.java)
                    intent.putExtra("serviceInfo", serviceInfo)
                    binding.root.context.startActivity(intent)
                }
            }
        }
    }


    private fun discoverServices() {
        val discoveryListener = object : DiscoveryListener {
            private val TAG = "DiscoveryListener"
            override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) {
                Log.d(TAG, "onStartDiscoveryFailed:${serviceType} ${errorCode}")
            }

            override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) {
                Log.d(TAG, "onStopDiscoveryFailed:${serviceType} ${errorCode}")
            }

            override fun onDiscoveryStarted(serviceType: String?) {
                Log.d(TAG, "onDiscoveryStarted:${serviceType} ")

            }

            override fun onDiscoveryStopped(serviceType: String?) {
                Log.d(TAG, "onDiscoveryStopped:${serviceType} ")
            }

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                Log.d(TAG, "onServiceFound:${serviceInfo} ")
                lifecycleScope.launch(Dispatchers.Main) {
                    if (serviceInfos.none { it.serviceName == serviceInfo.serviceName }) {
                        serviceInfos.add(serviceInfo)
                        deviceAdapter.submitList(serviceInfos)
                    }
                }
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                Log.d(TAG, "onServiceLost:${serviceInfo} ")
                lifecycleScope.launch(Dispatchers.Main) {
                    serviceInfos.removeIf { it.serviceName == serviceInfo.serviceName }
                    deviceAdapter.submitList(serviceInfos)
                }
            }
        }
        nsdManager.discoverServices("_rdp._tcp.", NsdManager.PROTOCOL_DNS_SD, discoveryListener)
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                nsdManager.stopServiceDiscovery(discoveryListener)
            }
        })
    }

}