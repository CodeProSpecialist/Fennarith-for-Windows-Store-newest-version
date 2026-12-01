package com.fennarith.solver

import com.fennarith.solver.engine.*
import org.junit.Test
import org.junit.Assert.*
import java.math.BigInteger
import kotlin.math.*

/** Independent checks, deliberately never crediting a nonempty result as correct. */
class CollegeIndependentSampleTest {
    private fun near(x: Double,y: Double) = x.isFinite() && abs(x-y)<=2e-7*maxOf(1.0,abs(y))
    private fun num(s:String):Double {
        val t=s.substringAfterLast("≈").trim().replace("−","-")
        val p=t.split("/")
        return if(p.size==2) p[0].toDouble()/p[1].toDouble() else t.toDouble()
    }
    private fun choose(n:Int,k:Int):BigInteger {
        if(k !in 0..n)return BigInteger.ZERO
        val row=Array(k+1){BigInteger.ZERO};row[0]=BigInteger.ONE
        for(i in 1..n)for(j in minOf(i,k) downTo 1)row[j]=row[j]+row[j-1]
        return row[k]
    }
    private fun det(m:List<List<Int>>):BigInteger =
        if(m.size==1)m[0][0].toBigInteger() else m[0].indices.fold(BigInteger.ZERO){s,j->
            s+(if(j%2==0)1 else -1).toBigInteger()*m[0][j].toBigInteger()*det(m.drop(1).map{row->row.filterIndexed{k,_->k!=j}})
        }
    private fun verify(name:String,a:Int,b:Int,r:String):Boolean? {
        val x=a.toDouble();val y=b.toDouble()
        fun scalar(v:Double)=near(num(r),v)
        fun big(v:BigInteger)=r.trim()==v.toString()
        fun integer(v:Int)=r.trim()==v.toString()
        fun values(vararg v:Double):Boolean {
            val actual=Regex("""[-−]?\d+(?:\.\d+)?(?:[eE][+-]?\d+)?(?:/\d+)?""").findAll(r).map{num(it.value)}.toList()
            return actual.size==v.size && actual.zip(v.toList()).all{(p,q)->near(p,q)}
        }
        fun root(v:Double)=r.startsWith("x = ")&&near(num(r.substringAfter("x = ")),v)
        return when(name){
            "College Algebra" -> if(b==2*a) r.startsWith("No solution") else root(y-x)
            "Precalculus" -> root(1+y/x)
            "Analytic Geometry" -> values(-2*sqrt(x*y),x-y,2*sqrt(x*y),x-y)
            "Calculus I" -> if(b%2==1) scalar(x*atan(sqrt(y))/sqrt(y)) else {
                val f=compileFn(r.substringAfter("="))
                listOf(.2,.4,.7).all{t->near(f(t),x*t.pow(a-1)*sin(y*t*t)+2*y*t.pow(a+1)*cos(y*t*t))}
            }
            "Calculus II" -> r.startsWith("Converges")&&near(num(r.substringAfter("·")),exp(-x*y/20)/x)
            "Calculus III" -> scalar((4*x*y-x*x-4+8*y)/3)
            "Linear Algebra" -> big(det(listOf(listOf(0,a,b,1),listOf(2,1,a,b),listOf(b,3,1,a),listOf(1,b,2,3))))
            "Discrete Mathematics" -> {
                val g=Array(2*a+1){Array(2*b+1){BigInteger.ZERO}};g[0][0]=BigInteger.ONE
                for(i in 0..2*a)for(j in 0..2*b)if(i+j>0&&!(i==a&&j==b))
                    g[i][j]=(if(i>0)g[i-1][j]else BigInteger.ZERO)+(if(j>0)g[i][j-1]else BigInteger.ZERO)
                big(g[2*a][2*b])
            }
            "Introduction to Mathematical Proofs" -> integer((1..a+b).first{(it-a)*(it-a-b)<0})
            "Set Theory" -> integer((1..100*a+b).count{it%(a+1)==0||it%(b+1)==0})
            "Mathematical Logic" -> big(choose(a+b-1,a)+choose(a+b-2,a-2))
            "Complex Analysis" -> big(35.toBigInteger()*(a+b).toBigInteger().pow(4))
            "Measure Theory" -> integer((0..maxOf(a,b)).count{(it<a) xor (it>=1&&it<=b)})
            "Functional Analysis" -> integer((0..7).maxOf{mask->
                val v=List(3){i->if(mask and (1 shl i)==0)1 else -1}
                listOf(a*v[0]-b*v[1]+v[2],2*v[0]+b*v[1]-2*v[2],-a*v[0]+v[2]).maxOf{abs(it)}
            })
            "Abstract Algebra I" -> integer((1..(a+10)*(b+21)).first{it*b%(a+10)==0&&it*a%(b+21)==0})
            "Abstract Algebra II" -> {
                var c=BigInteger.ONE;var d=BigInteger.ZERO
                repeat(5){val next=c+d*a.toBigInteger();c=c*a.toBigInteger()+d*b.toBigInteger();d=next}
                r=="$d"+"x + $c"
            }
            "Number Theory" -> big(a.toBigInteger().modPow((10000*a+b).toBigInteger(),(997+2*b).toBigInteger()))
            "Galois Theory" -> integer((1..a*(b+1)).first{it%a==0&&it%(b+1)==0})
            "Representation Theory" -> {
                val signs=List(a){1}+List(b){-1};var sum=0
                for(i in signs.indices)for(j in i+1 until signs.size)for(k in j+1 until signs.size)sum+=signs[i]*signs[j]*signs[k]
                integer(sum)
            }
            "Commutative Algebra" -> {
                val n=a+b-2-(a+2*b)%minOf(a,b)
                integer((0 until a).sumOf{i->(0 until b).count{j->i+j==n}})
            }
            "Non-Euclidean Geometry" -> near(cosh(num(r)),cosh(x/4)*cosh(y/5))
            "Projective Geometry" -> {
                val v=Regex("""-?\d+""").findAll(r).map{it.value.toInt()}.toList()
                v.size==3&&v.any{it!=0}&&a*v[0]+b*v[1]+v[2]==0&&v[0]-v[1]+(a+b)*v[2]==0
            }
            "Differential Geometry" -> values(x/(x*x+y*y),y/(x*x+y*y))
            "Topology" -> integer(2-2*a-b)
            "Algebraic Topology" -> {
                val g=(1..minOf(a,b)).last{a%it==0&&b%it==0}
                r==if(g==1)"H₁ = ℤ, H₂ = 0" else "H₁ = ℤ ⊕ ℤ/$g, H₂ = 0"
            }
            "Combinatorics" -> {
                val n=a+b+8;val s=Array(a+1){BigInteger.ZERO};s[0]=BigInteger.ONE
                repeat(n){for(k in a downTo 1)s[k]=k.toBigInteger()*(s[k]+s[k-1]);s[0]=BigInteger.ZERO}
                big(s[a])
            }
            "Graph Theory" -> big(a.toBigInteger().pow(b-1)*b.toBigInteger().pow(a-1))
            "Coding Theory" -> big((0..a).fold(BigInteger.ZERO){s,k->s+choose(a+b+10,k)})
            "Probability Theory" -> {
                val total=choose(2*a+2*b,a)
                val good=(2..a).fold(BigInteger.ZERO){s,k->s+choose(2*b,k)*choose(2*a,a-k)}
                val p=r.split("/");p.size==2&&p[0].toBigInteger()*total==p[1].toBigInteger()*good
            }
            "Mathematical Statistics I" -> {
                val m=listOf(a,b,a+b,a*a,b*b).average();values(m,sqrt(m/5))
            }
            "Mathematical Statistics II" -> {
                val obs=listOf(x,y,x+y+2);val n=obs.sum()
                scalar(obs.zip(listOf(n/4,n/4,n/2)).sumOf{(o,e)->(o-e)*(o-e)/e})
            }
            "Regression Analysis" -> values(y+2,x)
            "Bayesian Statistics" -> scalar((x+6)/(x+y+10)*(x+7)/(x+y+11))
            "Time Series" -> {
                val p=x/45;var mean=4.0;var v=0.0
                repeat(3){mean*=p;v=p*p*v+(y/3).pow(2)}
                values(mean,v)
            }
            "Scientific Computing" -> scalar(700+2*x+ln(1+exp(y-2*x)+exp(-3*x-y)))
            "Optimization" -> values(y/(x+y),x/(x+y),x*y/(x+y))
            "Operations Research" -> values(x/(x+y),60*x/((x+y)*y))
            "Mathematical Biology" -> values(y,x,2*PI/sqrt(x*y))
            "Mathematical Finance" -> scalar(10*x*(1-1.06.pow(-b))/.06+1000*1.06.pow(-b))
            "Senior Seminar" -> scalar(6+2*(x+y)/3)
            "Undergraduate Research" -> integer(120*a)
            "Senior Thesis" -> {
                val m=List(5){i->List(5){j->(if(i==j)a else 0)+(i+1)*(j+b)}}
                val d=det(m);r=="Direct: $d. Determinant lemma: $d."
            }
            "History of Mathematics" -> {
                val n=22*a+b;values(n*sin(PI/n),n*tan(PI/n))
            }
            "Mathematics for Secondary Teachers" -> r=="All real x"
            "Advanced Calculus" -> {
                val f=compileFn(r.substringAfter("="))
                fun factorial(n:Int)=(1..n).fold(1.0){acc,k->acc*k}
                listOf(-.2,-.1,0.0,.1,.2).all{t->
                    val expected=(0..6).sumOf{k->(0..k step 2).sumOf{j->
                        (-1.0).pow(j/2)*y.pow(j)*x.pow(k-j)/factorial(j)/factorial(k-j)
                    }*t.pow(k)}
                    near(f(t),expected)
                }
            }
            "Advanced Linear Algebra" -> r=="Eigenvalue $a, Jordan block sizes 3 and 1."
            "Ordinary Differential Equations" -> r=="y(t) = (t + "+b+"t²)e^(-"+a+"t)"
            "Partial Differential Equations" -> r=="u(x,t) = e^(-"+(b*a*a)+"t)sin("+a+"x) + e^(-"+(b*(a+1)*(a+1))+"t)sin("+(a+1)+"x)"
            "Dynamical Systems" -> {
                val rate=(22*x+y)/250+.15
                fun stability(slope:Double)=when{
                    abs(abs(slope)-1)<1e-12->"linear test inconclusive"
                    abs(slope)<1->"attracting"
                    else->"repelling"
                }
                values(0.0,1-1/rate)&&r.contains("0 ("+stability(rate)+")")&&r.endsWith("("+stability(2-rate)+")")
            }
            "Mathematical Modeling" -> near(num(r.removeSuffix(" min")),100*ln(x)/y)
            "Real Analysis I" -> {
                val p=x/(x+y)
                values(p.pow(a)*(1-p).pow(b),p)
            }
            "Real Analysis II" -> r=="n[$a/(n+1) + $b/(n+2)] → "+(a+b)
            "Fourier Analysis" -> values(x*y/2,2.0,x*y/2,3.0)
            "Euclidean Geometry" -> {
                val sides=listOf(x,x+y,y+1)
                val c=acos((sides[0].pow(2)+sides[1].pow(2)-sides[2].pow(2))/(2*sides[0]*sides[1]))
                val area=sides[0]*sides[1]*sin(c)/2
                val angles=sides.indices.map{i->
                    val u=sides[(i+1)%3];val v=sides[(i+2)%3]
                    Math.toDegrees(acos((u*u+v*v-sides[i]*sides[i])/(2*u*v)))
                }
                values(area,sides.sum(),*angles.toDoubleArray())
            }
            "Cryptography" -> {
                val p=1019.toBigInteger();val base=2.toBigInteger()
                val e=7*a+b;val f=9*b+a
                r=="Public values "+base.modPow(e.toBigInteger(),p)+" and "+base.modPow(f.toBigInteger(),p)+". Shared residue "+base.modPow((e*f).toBigInteger(),p)+"."
            }
            "Design Theory" -> {
                val v=a+b+8;val rep=y*(v-1)/(a-1);val blocks=v*rep/x
                values(rep,blocks)&&r.endsWith(if(rep==floor(rep)&&blocks==floor(blocks))"Passes these necessary tests." else "No such design.")
            }
            "Stochastic Processes" -> {
                val m=Regex("""π = \(([^,]+), ([^)]+)\), λ₂ = (.+)""").matchEntire(r)
                m!=null&&near(num(m.groupValues[1]),y/(x+y))&&near(num(m.groupValues[2]),x/(x+y))&&near(num(m.groupValues[3]),1-(x+y)/50)
            }
            "Numerical Analysis" -> {
                val h=y/20
                scalar(exp(x/4)*(8*sinh(h/2)-sinh(h))/(3*h))
            }
            "Linear Programming" -> {
                val vertices=listOf(0.0 to 0.0,4.0 to 0.0,3.0 to 2.0,0.0 to 3.5)
                val best=vertices.maxOf{(p,q)->x*p+y*q}
                val m=Regex("""Maximum ([^ ]+) at (.+)""").matchEntire(r)
                if(m==null||!near(num(m.groupValues[1]),best))false else {
                    val points=Regex("""\(([^,]+), ([^)]+)\)""").findAll(m.groupValues[2]).map{num(it.groupValues[1]) to num(it.groupValues[2])}.toList()
                    val expected=vertices.filter{(p,q)->near(x*p+y*q,best)}
                    points.size==expected.size&&points.toSet()==expected.toSet()
                }
            }
            "Game Theory" -> values((y+2)/(x+y+3),(y+1)/(x+y+3),(x*y-2)/(x+y+3))
            "Trigonometry" -> {
                val families=r.substringBefore("(k").split(Regex("""\s+or\s+"""))
                val roots=families.mapNotNull{part->
                    val expr=part.substringAfter("x = ","").trim()
                    runCatching{listOf(0.0,1.0,2.0).map{k->evaluate(expr,mapOf("k" to k))}}.getOrNull()
                }
                roots.size==2&&roots.all{seq->seq.all{t->near(sin(x*t+y),.5)}&&near(abs(seq[1]-seq[0]),2*PI/x)}&&
                    abs(sin((roots[0][0]-roots[1][0])*x/2))>1e-5
            }
            else -> null
        }
    }
    @Test fun independentlyVerifiedSamples(){
        val failures=mutableListOf<String>();val uncovered=mutableListOf<String>();var passed=0
        for(course in COLLEGE_COURSES){
            for(round in 0..24){
                val a=round/20+2;val b=round%20+2
                val id=round*course.kinds+1
                val problem=course.problem(id)
                try{
                    val result=problem.solve().result
                    when(verify(course.name,a,b,result)){
                        true->passed++
                        false->failures+="${course.name} #$id: ${problem.prompt} => $result"
                        null->uncovered+="${course.name} #$id"
                    }
                }catch(e:Exception){failures+="${course.name} #$id: ${e.message}"}
            }
        }
        val report="Independent passes: $passed; failures: ${failures.size}; not independently checked: ${uncovered.size}\n"+failures.joinToString("\n")+"\nUncovered:\n"+uncovered.joinToString("\n")
        java.io.File("build/mathcheck").mkdirs()
        java.io.File("build/mathcheck/college-independent.txt").writeText(report)
        println(report)
        assertTrue(report,failures.isEmpty() && uncovered.isEmpty() && passed == 1525)
    }
}
