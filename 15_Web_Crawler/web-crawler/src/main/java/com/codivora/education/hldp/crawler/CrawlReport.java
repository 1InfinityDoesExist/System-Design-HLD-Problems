package com.codivora.education.hldp.crawler;

import java.util.List;

record CrawlReport(
    List<String> trace,
    int pagesStored,
    int urlDupSkips,
    int robotsDrops,
    int trapDrops,
    int contentDups) {}
