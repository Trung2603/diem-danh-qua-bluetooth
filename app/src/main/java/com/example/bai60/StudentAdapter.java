package com.example.bai60;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import java.util.HashSet;
import java.util.List;

public class StudentAdapter extends ArrayAdapter<String> {
    private Context context;
    private List<String> students;
    private HashSet<String> attendedStudents;

    public StudentAdapter(Context context, List<String> students, HashSet<String> attendedStudents) {
        super(context, 0, students);
        this.context = context;
        this.students = students;
        this.attendedStudents = attendedStudents;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;

        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(android.R.layout.simple_list_item_1, parent, false);
            holder = new ViewHolder();
            holder.textView = convertView.findViewById(android.R.id.text1);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        String student = students.get(position);
        holder.textView.setText(student);
        holder.textView.setTextColor(Color.BLACK); // Đặt màu chữ thành đen

        if (attendedStudents.contains(student)) {
            holder.textView.setBackgroundColor(Color.GREEN);
        } else {
            holder.textView.setBackgroundColor(Color.TRANSPARENT);
        }

        return convertView;
    }

    // Cập nhật danh sách sinh viên khi có thay đổi
    public void updateStudents(List<String> newStudents) {
        this.students.clear();
        this.students.addAll(newStudents);
        notifyDataSetChanged();
    }

    private static class ViewHolder {
        TextView textView;
    }
}
