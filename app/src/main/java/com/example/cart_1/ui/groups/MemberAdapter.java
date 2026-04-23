package com.example.cart_1.ui.groups;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.cart_1.R;
import java.util.List;

public class MemberAdapter extends RecyclerView.Adapter<MemberAdapter.MemberViewHolder> {

    private List<Member> members;

    public static class Member {
        String uid;
        String name;
        boolean isAdmin;

        public Member(String uid, String name, boolean isAdmin) {
            this.uid = uid;
            this.name = name;
            this.isAdmin = isAdmin;
        }

        public boolean isAdmin() {
            return isAdmin;
        }
    }

    public MemberAdapter(List<Member> members) {
        this.members = members;
    }

    public void setMembers(List<Member> members) {
        this.members = members;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MemberViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_member, parent, false);
        return new MemberViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MemberViewHolder holder, int position) {
        Member member = members.get(position);
        holder.textMemberName.setText(member.name);
        holder.textMemberRole.setVisibility(member.isAdmin ? View.VISIBLE : View.GONE);
    }

    @Override
    public int getItemCount() {
        return members.size();
    }

    static class MemberViewHolder extends RecyclerView.ViewHolder {
        TextView textMemberName;
        TextView textMemberRole;

        public MemberViewHolder(@NonNull View itemView) {
            super(itemView);
            textMemberName = itemView.findViewById(R.id.textMemberName);
            textMemberRole = itemView.findViewById(R.id.textMemberRole);
        }
    }
}
