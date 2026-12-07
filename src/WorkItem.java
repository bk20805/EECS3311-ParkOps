record WorkItem(String bookingId, String closedSpaceId, int bookingVersion, int policyVersion) {
    String key() {return bookingId+":"+bookingVersion+":"+policyVersion;}
}