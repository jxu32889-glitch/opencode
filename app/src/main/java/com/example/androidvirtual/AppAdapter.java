package com.example.androidvirtual;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;
import java.util.List;

public class AppAdapter extends BaseAdapter {

    private final Context context;
    private final List<AppStore.AppInfo> apps;

    public AppAdapter(Context context, List<AppStore.AppInfo> apps) {
        this.context = context;
        this.apps = apps;
    }

    @Override
    public int getCount() {
        return apps.size();
    }

    @Override
    public Object getItem(int position) {
        return apps.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View view = convertView;
        if (view == null) {
            view = LayoutInflater.from(context).inflate(android.R.layout.simple_list_item_1, parent, false);
        }

        AppStore.AppInfo app = apps.get(position);
        TextView textView = view.findViewById(android.R.id.text1);
        textView.setText(app.name + " (" + app.version + ")");
        
        return view;
    }
}