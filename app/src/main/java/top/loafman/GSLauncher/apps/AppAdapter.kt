package top.loafman.GSLauncher.apps

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.TextView
import top.loafman.GSLauncher.R

/**
 * 应用网格适配器（GridView）
 */
class AppAdapter(
    private val context: Context,
    private var apps: List<AppInfo> = emptyList()
) : BaseAdapter() {

    private val inflater = LayoutInflater.from(context)

    override fun getCount(): Int = apps.size

    override fun getItem(position: Int): AppInfo = apps[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val holder: ViewHolder
        val view: View
        if (convertView == null) {
            view = inflater.inflate(R.layout.item_app, parent, false)
            holder = ViewHolder(
                icon = view.findViewById(R.id.appIcon),
                label = view.findViewById(R.id.appLabel)
            )
            view.tag = holder
        } else {
            view = convertView
            holder = view.tag as ViewHolder
        }

        val app = apps[position]
        holder.icon.setImageDrawable(app.loadIcon(context.packageManager))
        holder.label.text = app.label
        return view
    }

    fun submit(newApps: List<AppInfo>) {
        apps = newApps
        notifyDataSetChanged()
    }

    private data class ViewHolder(val icon: ImageView, val label: TextView)
}
