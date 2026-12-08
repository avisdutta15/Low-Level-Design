package com.lld.splitwise.service;

import com.lld.splitwise.entities.*;

import java.util.*;

// Simplifies debts using greedy heap algorithm.
// Net balance per user > separate into givers/receivers > match biggest pairs.
public class SettleUpService {

    public void simplifyDebts(Group group) {
        // Calculate net balance per user across all pairwise balances
        // positive net = others owe me (I'm a giver in settlement -- will receive money)
        // negative net = I owe others (I'm a receiver in settlement -- will give money)
        Map<String, Double> netBalances = new HashMap<>();
        for (User member : group.getMembers()) {
            double net = 0;
            BalanceSheet sheet = group.getBalanceSheets().get(member);
            for (double val : sheet.getBalances().values()) {
                net += val;
            }
            if (Math.abs(net) > 0.01) {
                netBalances.put(member.getId(), net);
            }
        }

        // Both heaps store positive amounts. Comparator gives max-heap (biggest first).
        Comparator<double[]> maxFirst = (a, b) -> Double.compare(b[0], a[0]);

        // givers: net positive = owed by others > will receive in settlement
        // double[0] = amount, we store userId separately
        PriorityQueue<double[]> giverHeap = new PriorityQueue<>(maxFirst);
        PriorityQueue<double[]> receiverHeap = new PriorityQueue<>(maxFirst);

        // We need to map index back to userId, so use a list-based approach
        Map<Integer, String> indexToId = new HashMap<>();
        int idx = 0;

        for (Map.Entry<String, Double> entry : netBalances.entrySet()) {
            if (entry.getValue() > 0.01) {
                giverHeap.offer(new double[]{entry.getValue(), idx});
                indexToId.put(idx, entry.getKey());
                idx++;
            } else if (entry.getValue() < -0.01) {
                receiverHeap.offer(new double[]{Math.abs(entry.getValue()), idx});
                indexToId.put(idx, entry.getKey());
                idx++;
            }
        }

        System.out.println("    === Simplified Debts for \"" + group.getName() + "\" ===");
        List<String> settlements = new ArrayList<>();

        while (!giverHeap.isEmpty() && !receiverHeap.isEmpty()) {
            double[] giver = giverHeap.poll();
            double[] receiver = receiverHeap.poll();

            double settled = Math.min(giver[0], receiver[0]);

            String giverId = indexToId.get((int) giver[1]);
            String receiverId = indexToId.get((int) receiver[1]);

            // Find names
            String giverName = "", receiverName = "";
            for (User m : group.getMembers()) {
                if (m.getId().equals(giverId)) giverName = m.getName();
                if (m.getId().equals(receiverId)) receiverName = m.getName();
            }

            settlements.add(String.format("      %s pays %s $%.2f", receiverName, giverName, settled));

            double giverRemain = giver[0] - settled;
            double receiverRemain = receiver[0] - settled;

            if (giverRemain > 0.01) giverHeap.offer(new double[]{giverRemain, giver[1]});
            if (receiverRemain > 0.01) receiverHeap.offer(new double[]{receiverRemain, receiver[1]});
        }

        if (settlements.isEmpty()) {
            System.out.println("      All settled! No payments needed.");
        } else {
            for (String s : settlements) System.out.println(s);
        }
    }
}
