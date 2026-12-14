package example

import scala.util.Try

import scala.scalajs.js

import example.map.MapApp
import example.{Bundesland, DataLoader}

@main def main(args: String*) =
  val hasDom = Try(js.Dynamic.global.document).toOption
    .map(doc => doc != js.undefined && doc != null)
    .getOrElse(false)
  val weihnachtsmärkte = DataLoader.getWeihnachtsmärkteByBundesland(Bundesland.`Nordrhein-Westfalen`)
  println(weihnachtsmärkte.take(5))
  println(s"#Weihnachtsmärkte: ${weihnachtsmärkte.size}")
  if hasDom then MapApp.start()
  else println(s"Started with args: ${args.mkString}")
