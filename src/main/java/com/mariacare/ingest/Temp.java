class Order {
    Integer timestamp;
    Integer status;
}

class OrderList {
    List<Order> orders;
    List<Integer> prefixSum;

    OrderList(List<Order> orders) {
//        this.orders = sortOrders(orders); // comparator.compareInt(order.timestamp). thenCompareInt(status)
//        this.prefixSum = countPrefix(this.orders);
        this.orders = new ArrayList<>();
        this.prefixSum = new ArrayList<>();
    }

    public void ingestOrder(Order order) {
        int n = this.orders.size();
        // validation on timestamp
        this.orders.add(order);
        if(n == 0) {
            this.prefixSum.add(order.status);
        } else {
            this.prefixSum.add(this.prefixSum.get(n - 1) + order.status);
        }
    }
    public Intger countAssignedOrders(Integer startTimestamp, Integer endTimestamp) {
        int startIndex = upperBound(startTimestamp); // >=
        int endIndex = lowerBound(endTimestamp); // <=
        if(endIndex > startIndex) {
            return this.prefixSum[endIndex] - this.prefixSum[startIndex] + orders.get(startIndex).status;
        } else {
            return 0;
        }

    }
}

/*
Repair Orders List: [(timestamp, status)]
timestamp: integer
status: 0 / 1  -- 1 = assigned to a technician
Queries: [startTime, endTime]
Eg. [(1, 0), (3, 1), (3, 1), (3, 1), (3, 0), (4, 1), (6, 0), (8, 1), (8,0), (8,1), (8,1), (8,1), (8,1)]


 high = n-1, low = 0
 mid = low + (high-low)/2;

 upper bound:
 if(arr[mid] > key) {
 high = mid - 1;
 } else if(arr[mid] < key) {
    ans = mid;
    low = mid + 1;
 } else {
    ans = mid;
    high = mid-1;
 }
 */