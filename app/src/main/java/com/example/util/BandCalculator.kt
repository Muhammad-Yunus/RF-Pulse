package com.example.util

import com.example.model.RadioAccessTech

data class BandInfo(
  val shortName: String,
  val frequencyLabel: String,
  val fullName: String,
)

object BandCalculator {

  fun resolveBand(rat: RadioAccessTech, arfcn: Int?): BandInfo {
    return when (rat) {
      RadioAccessTech.LTE -> resolveLteBand(arfcn)
      RadioAccessTech.NR -> resolveNrBand(arfcn)
      RadioAccessTech.WCDMA -> resolveWcdmaBand(arfcn)
      RadioAccessTech.GSM -> resolveGsmBand(arfcn)
    }
  }

  fun resolveLteBand(earfcn: Int?): BandInfo {
    if (earfcn == null || earfcn < 0) {
      return BandInfo(shortName = "LTE", frequencyLabel = "--", fullName = "4G LTE")
    }
    return when (earfcn) {
      in 0..599 -> BandInfo("B1", "2100 MHz", "B1 (2100 MHz)")
      in 600..1199 -> BandInfo("B2", "1900 MHz", "B2 (1900 MHz)")
      in 1200..1949 -> BandInfo("B3", "1800 MHz", "B3 (1800 MHz)")
      in 1950..2399 -> BandInfo("B4", "1700 MHz", "B4 (1700 MHz)")
      in 2400..2649 -> BandInfo("B5", "850 MHz", "B5 (850 MHz)")
      in 2750..3449 -> BandInfo("B7", "2600 MHz", "B7 (2600 MHz)")
      in 3450..3799 -> BandInfo("B8", "900 MHz", "B8 (900 MHz)")
      in 5010..5179 -> BandInfo("B12", "700 MHz", "B12 (700 MHz)")
      in 5180..5279 -> BandInfo("B13", "700 MHz", "B13 (700 MHz)")
      in 5730..5849 -> BandInfo("B17", "700 MHz", "B17 (700 MHz)")
      in 6150..6449 -> BandInfo("B20", "800 MHz", "B20 (800 MHz)")
      in 9210..9659 -> BandInfo("B28", "700 MHz", "B28 (700 MHz)")
      in 37750..38249 -> BandInfo("B38", "2600 MHz", "B38 (2600 MHz)")
      in 38650..39649 -> BandInfo("B40", "2300 MHz", "B40 (2300 MHz)")
      in 39650..41589 -> BandInfo("B41", "2500 MHz", "B41 (2500 MHz)")
      in 41590..43589 -> BandInfo("B42", "3500 MHz", "B42 (3500 MHz)")
      in 65536..67535 -> BandInfo("B66", "1700 MHz", "B66 (1700 MHz)")
      in 68586..68935 -> BandInfo("B71", "600 MHz", "B71 (600 MHz)")
      else -> BandInfo("LTE", "EARFCN $earfcn", "LTE ($earfcn)")
    }
  }

  fun resolveNrBand(nrarfcn: Int?): BandInfo {
    if (nrarfcn == null || nrarfcn < 0) {
      return BandInfo(shortName = "NR", frequencyLabel = "--", fullName = "5G NR")
    }
    return when (nrarfcn) {
      in 422000..434000 -> BandInfo("n1", "2100 MHz", "n1 (2100 MHz)")
      in 434001..440000 -> BandInfo("n66", "2100 MHz", "n66 (2100 MHz)")
      in 386000..398000 -> BandInfo("n2", "1900 MHz", "n2 (1900 MHz)")
      in 361000..376000 -> BandInfo("n3", "1800 MHz", "n3 (1800 MHz)")
      in 173800..178800 -> BandInfo("n5", "850 MHz", "n5 (850 MHz)")
      in 524000..538000 -> BandInfo("n7", "2600 MHz", "n7 (2600 MHz)")
      in 185000..192000 -> BandInfo("n8", "900 MHz", "n8 (900 MHz)")
      in 151600..160600 -> BandInfo("n28", "700 MHz", "n28 (700 MHz)")
      in 460000..480000 -> BandInfo("n40", "2300 MHz", "n40 (2300 MHz)")
      in 499200..537999 -> BandInfo("n41", "2500 MHz", "n41 (2500 MHz)")
      in 123400..130400 -> BandInfo("n71", "600 MHz", "n71 (600 MHz)")
      in 620000..653333 -> BandInfo("n78", "3500 MHz", "n78 (3500 MHz)")
      in 653334..680000 -> BandInfo("n77", "3700 MHz", "n77 (3700 MHz)")
      in 693334..733333 -> BandInfo("n79", "4700 MHz", "n79 (4700 MHz)")
      in 2054166..2104165 -> BandInfo("n257", "28 GHz", "n257 (28 GHz)")
      in 2016667..2054165 -> BandInfo("n258", "26 GHz", "n258 (26 GHz)")
      else -> BandInfo("NR", "ARFCN $nrarfcn", "NR ($nrarfcn)")
    }
  }

  fun resolveWcdmaBand(uarfcn: Int?): BandInfo {
    if (uarfcn == null || uarfcn < 0) {
      return BandInfo(shortName = "3G", frequencyLabel = "--", fullName = "3G WCDMA")
    }
    return when (uarfcn) {
      in 10562..10838 -> BandInfo("B1", "2100 MHz", "B1 (2100 MHz)")
      in 9662..9938 -> BandInfo("B2", "1900 MHz", "B2 (1900 MHz)")
      in 4357..4458 -> BandInfo("B5", "850 MHz", "B5 (850 MHz)")
      in 2937..3088 -> BandInfo("B8", "900 MHz", "B8 (900 MHz)")
      else -> BandInfo("3G", "UARFCN $uarfcn", "WCDMA ($uarfcn)")
    }
  }

  fun resolveGsmBand(arfcn: Int?): BandInfo {
    if (arfcn == null || arfcn < 0) {
      return BandInfo(shortName = "2G", frequencyLabel = "--", fullName = "2G GSM")
    }
    return when (arfcn) {
      in 0..124, in 975..1023 -> BandInfo("GSM900", "900 MHz", "GSM 900")
      in 512..885 -> BandInfo("DCS1800", "1800 MHz", "DCS 1800")
      in 128..251 -> BandInfo("GSM850", "850 MHz", "GSM 850")
      else -> BandInfo("2G", "ARFCN $arfcn", "GSM ($arfcn)")
    }
  }
}
